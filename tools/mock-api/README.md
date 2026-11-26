# wardStock mock API

A zero-dependency Node.js (v18+) mock of the wardStock backend, so the Android app can run on an emulator without the production server. All data is in memory and resets when the process restarts.

## Run

```
node tools/mock-api/server.js            # port 5623
node tools/mock-api/server.js --port 5700 [--host 0.0.0.0]
```

Every request is logged as `METHOD path -> status (ms)`.

## Pointing the app at it

The Android emulator reaches the host machine at `10.0.2.2`. In `utils/env.kt` use:

```
const val BaseURL  = "http://10.0.2.2:5623/api/"
const val ImageUrl = "http://10.0.2.2:5623"
```

Image paths in the data (`/uploads/drugs/para500.png`, ...) are appended to `ImageUrl`; the server serves them itself (generated PNG placeholders, plus anything uploaded through the API). Cleartext HTTP must be allowed by the app (it already talks to an `http://` server).

RabbitMQ is not part of this mock. The Home screen receives dispense orders from a RabbitMQ queue (`RabbitHost` in `env.kt`); without a broker the app just keeps retrying the connection. The pending prescription is still shown through `GET dispense/prescription/order`.

## Test accounts (password `1234` for all)

| username     | role                  |
|--------------|-----------------------|
| `super`      | SUPER                 |
| `admin`      | SERVICE               |
| `pharmacist` | PHARMACIST            |
| `pharmasst`  | PHARMACIST_ASSISTANCE |
| `headnurse`  | HEAD_NURSE            |
| `nurse`      | NURSE                 |

`auth/verify-drug` (override for priority 2/3 drugs) returns `OVERRIDDEN` for every role except NURSE (403). `nurse` has two fingerprint records, `bio-nurse-1` and `bio-nurse-2`; `POST auth/login/vein {"bid":"bio-nurse-1"}` logs in as nurse.

## Auth and errors

Login returns a JWT-style bearer token (signed with a fixed secret, so tokens survive a server restart). All endpoints except `auth/*`, `/uploads/*` and the mock helpers need `Authorization: Bearer <token>` and answer 401 otherwise. Responses use `{ "message": string, "success": boolean, "data": ... }`; errors keep that shape with `success:false`, `data:null` and a human readable `message` (400 validation, 401/403 auth, 404 not found, 409 conflict).

## Seed data

- 15 drugs (one expired, two near expiry, one inactive, priorities 1-3), 2 machines, 60 inventory slots (positions 1-60; 1-30 on machine 1, 31-60 on machine 2), 14 groups. Stock covers empty, below-min, normal and above-max cases; 26 slots are unlinked and position 60 is disabled.
- `drugLot` is `dd-MM-yyyy` and `drugExpire` is an ISO instant, because that is what the app parses.
- Prescription `1` (patient with 4 items: receive, pending, waiting, error) is the current order. Prescription `2` can be loaded by scanning/fetching `GET dispense/2`.

## Stateful behaviour

Everything is mutable in memory: users (multipart create/update with image upload, delete), drugs (multipart), machines, inventory, group inventory, fingerprints, refill (`PATCH group-inventory/stock/{inventoryId}` with `{"inventoryQty": n}` sets the quantity, which is then reflected in `inventory`, `group-inventory`, `group-inventory/stock` and `reports/below-min-max`), and order status (`dispense/order/status/{pending|receive|error|complete}/...`). `dispense/prescription/order/clear` empties the current order (the next `GET dispense/prescription/order` returns 404 `Prescription not found`) and `GET dispense/{id}` makes that prescription current again. Deleting a drug, machine or inventory slot that is still referenced answers 409.

## Mock-only helpers (not part of the real API, no auth)

- `POST /__mock/reset` restores all seed data.
- `POST /__mock/prescription[?fresh=1]` restores prescriptions 1 and 2 and makes 1 current (`fresh=1` sets every item to `waiting`).
- `GET /health`.
