# WardStock Design System ("Clinical Calm")

Foundation for every screen of the kiosk app. Build screens ONLY from what is listed here.
Material3 1.5 (Compose BOM 2026.11.01). Light theme only. Thai + English.

Packages
- `ui.theme` : `WardStockTheme`, `WsTheme` (tokens), `WsTone`, `WsMotionState`
- `ui.designsystem` : `Modifier.pressScale`, `Modifier.shimmer`, `WsIcons`, `WsTransitions`
- `ui.designsystem.components` : all components below

`WardStockTheme` already wraps the app (App.kt). Do not wrap again except in `@Preview`s
(use `WardStockTheme { ... }`).

## 1. Tokens

Read tokens at call time inside composables. Never hardcode colors, dp sizes or durations.

### Colors
| Need | Use |
|---|---|
| Page background | `MaterialTheme.colorScheme.background` (#F3F6FB) |
| Card / sheet / dialog surface | `MaterialTheme.colorScheme.surface` (white) |
| Body text / secondary text | `colorScheme.onSurface` / `colorScheme.onSurfaceVariant` |
| Brand navy (headings, selected) | `WsTheme.colors.brand` (= `colorScheme.primary`) |
| Primary action blue, focus | `WsTheme.colors.action` (= `colorScheme.secondary`) |
| Card border / divider | `colorScheme.outlineVariant`; input border `colorScheme.outline` |
| Semantic solid fill + text on it | `WsTheme.colors.success/warning/danger/info` + `onSuccess/...` |
| Semantic tinted surface + text/icon on it | `successContainer/onSuccessContainer`, same for warning/danger/info/neutral |
| Semantic text/icon on white or page | `WsTheme.colors.text(tone)` or `successText/warningText/dangerText/infoText` |
| Header gradients | `WsTheme.colors.headerGradient` (bars), `heroGradient` (Home), `backgroundGradient` |
| Resolve by tone | `WsTheme.colors.accent(tone) / onAccent(tone) / container(tone) / onContainer(tone) / text(tone)` |

`WsTone { Neutral, Info, Success, Warning, Danger }` is the single vocabulary for badges, dialogs,
messages, avatars. Warning solid is amber: put DARK text (`onWarning`) on it, never white.
Do not use the solid `warning` for text or small icons on white (fails contrast): use
`warningText` or a container.
All text/background pairs above meet WCAG AA.

### Typography (`MaterialTheme.typography`)
Anuphan: display*, headline*, title*. IBM Plex Sans Thai Looped: body*, label*.
Line heights are Thai-safe (body >= 1.55x), letter spacing is 0.
Sizes (sp): displayL 56, displayM 44, displayS 36, headlineL 32, headlineM 28, headlineS 24,
titleL 22, titleM 20, titleS 18, bodyL 18, bodyM 16, bodyS 14, labelL 18, labelM 14, labelS 12.
`WsTheme.typography.numeralXL/numeralLarge/numeralMedium/numeralSmall` (64/44/32/22): Anuphan bold
tabular numerals for quantities, counters, clocks.
Never set `fontFamily`/`letterSpacing`/`lineHeight` by hand. Use `color =` and `maxLines` only.

### Spacing (`WsTheme.spacing`)
`xxs 4, xs 8, sm 12, md 16, lg 24, xl 32, xxl 48`, plus
`touchMin 56` (any tappable), `touchLarge 64` (the primary action), `screenHorizontal 24`,
`screenVertical 16`, `iconSm 20, iconMd 24, iconLg 32, iconXl 48`.

### Shapes (`WsTheme.shapes`, also mapped to `MaterialTheme.shapes`)
`card 20, button 16, field 16, small 12, pill (full), dialog 28, sheet (28 top)`.

### Elevation (`WsTheme.elevation`)
Surfaces are flat with a 1dp outline (`outlineWidth`); selected = 2dp (`outlineWidthSelected`).
Soft shadow only for `raised` cards (`raised 6dp`), menus/snackbars (`floating 8dp`),
dialogs/sheets (`overlay 16dp`). Shadow colors: `shadowAmbient`, `shadowSpot`.

### Motion (`WsTheme.motion`)
Durations `durationShort 150 / durationMedium 250 / durationLong 400` ms.
Easings `emphasized`, `emphasizedDecelerate`, `emphasizedAccelerate`, `standard`.
Specs (all collapse to instant when system animations are off):
`motion.short()`, `motion.medium()`, `motion.long()`, `motion.tween(ms, delay, easing)`,
`motion.spring(damping, stiffness)`, `motion.pressSpring()`; `motion.reduceMotion` is the flag.
Use these in `animate*AsState(animationSpec = WsTheme.motion.short())`. Never write
`tween(300)` yourself. Outside composition use `WsMotionState.reduceMotion`.

### Modifiers
- `Modifier.pressScale(interactionSource, pressedScale = 0.97f)` spring press feedback. Put it
  BEFORE `clickable`. Built into WsCard/WsButton/WsListItem/WsChip/WsSegmentedTabs.
- `Modifier.shimmer(shape)` skeleton fill + sweep (static without animations). Prefer
  `WsSkeletonBox` / `WsLoadingSkeleton`.

### Icons
Only `material-icons-core` is available: `Icons.Default.*` and `Icons.AutoMirrored.Filled.*`
(e.g. Add, Check, Close, Clear, Search, Settings, Person, Lock, Warning, Info, CheckCircle,
Refresh, Delete, Edit, Home, Menu, ArrowBack). Extended icons (Visibility, Remove, ...) are NOT
dependencies: use `WsIcons.Visibility`, `WsIcons.VisibilityOff`, `WsIcons.Remove`.

## 2. Components (`ui.designsystem.components`)

All take `modifier: Modifier = Modifier` as first optional parameter.

### Actions
```kotlin
WsButton(text, onClick, variant = Primary|Secondary|Tonal|Danger|Text, size = Medium(56)|Large(64),
         leadingIcon = null, loading = false, enabled = true, fullWidth = false)
WsButton("Dispense", ::onDispense, size = WsButtonSize.Large, fullWidth = true, loading = busy)

WsIconButton(icon, contentDescription, onClick, variant = Standard|Filled|Tonal|Outlined|Danger,
             size = 56.dp, enabled = true, tint = Unspecified)
WsIconButton(Icons.Default.Settings, stringResource(R.string.setting), onClick = ::open)
```
`loading` keeps the button width and ignores clicks. `contentDescription` is required.

### Containers
```kotlin
WsCard(onClick = null, selected = false, enabled = true, raised = false,
       containerColor = surface, contentPadding = PaddingValues(16.dp), shape = card) { ColumnScope }
WsCard(onClick = { select(item) }, selected = item == current) { Text(item.name) }

WsListItem(title, subtitle = null, overline = null, leading = null, trailing = null,
           onClick = null, selected = false, enabled = true)
WsListItem(drug.name, subtitle = drug.unit, leading = { WsAvatar(text = drug.name) },
           trailing = { WsStatusBadge("Low", tone = WsTone.Warning) }, onClick = ::edit)

WsAvatar(icon = null, text = null, tone = Info, size = 48.dp)
```

### Navigation chrome
```kotlin
WsTopBar(title, subtitle = null, onBack = null, variant = Surface|Brand|Hero, actions = {})
WsTopBar(stringResource(R.string.manage_drug), onBack = { navController.popBackStack() },
         actions = { WsIconButton(Icons.Default.Add, "Add", onClick = ::add) })

WsScaffold(topBar = {}, bottomBar = {}, messenger = null, containerColor = background) { padding -> }
WsSegmentedTabs(options: List<String>, selectedIndex, onSelectedChange)
```
Use `variant = Hero` only on Home. Pass `onBack` only when the screen can go back.
`WsScaffold` = background + bars + message host; apply the `padding` it gives you.

### Inputs
```kotlin
WsTextField(value, onValueChange, label = null, placeholder = null, supportingText = null,
            errorText = null, leadingIcon = null, trailingContent = null, isPassword = false,
            enabled = true, readOnly = false, singleLine = true, minLines = 1, maxLines,
            keyboardOptions, keyboardActions, visualTransformation, interactionSource)
WsSearchField(query, onQueryChange, placeholder = "Search", onSearch = null, enabled = true)
WsDropdownField(selected: T?, options: List<T>, onSelected, optionLabel: (T) -> String,
                label = null, placeholder = null, supportingText = null, errorText = null,
                leadingIcon = null, enabled = true)
WsQuantityStepper(value, onValueChange, min = 0, max = Int.MAX_VALUE, step = 1, enabled = true)
WsChip(label, selected, onClick, leadingIcon = null, enabled = true)   // filter chip
```
`errorText != null` puts the field in error state and replaces `supportingText`.
`isPassword` adds the masked text + show/hide toggle.

### Feedback
```kotlin
WsStatusBadge(text, tone = Neutral, icon = null, dot = false)
WsEmptyState(title = default, message = null, icon = Search, actionLabel = null, onAction = null)
WsErrorState(title = default, message = null, onRetry = null, retryLabel = default)
WsLoadingSkeleton(variant = List|Grid, count = 6, columns = 3)   // + WsSkeletonBox(modifier, shape)
WsAnimatedCounter(count, style = WsTheme.typography.numeralLarge, color = Unspecified)
```
`WsEmptyState` / `WsErrorState` fill their parent: put them where the list would be.

### Dialogs and sheets
```kotlin
WsDialog(onDismissRequest, title, primaryAction = WsDialogAction(label, onClick, enabled, loading),
         body = null, tone = Neutral|Info|Success|Warning|Danger, icon = tone default,
         secondaryAction = null, dismissOnOutsideClick = true) { optional extra content }
WsBottomSheet(onDismissRequest, title = null, sheetState = rememberWsBottomSheetState()) { ... }
```
`tone = Danger` makes the primary button red (use for delete / irreversible). Set
`dismissOnOutsideClick = false` for dialogs that must be answered (this also disables Back).
`WsBottomSheet` hides the experimental Material3 `ModalBottomSheet` opt-in.

### Messages (replaces Toast)
```kotlin
val messenger = rememberWsMessenger()
WsScaffold(messenger = messenger) { ... }          // or WsMessageHost(messenger, Modifier.align(BottomCenter))
messenger.success(R.string.saved)    // also error(), warning(), info(), show(text, tone, actionLabel, onAction)
messenger.error("Dispense failed")
```
Calls are non-suspending and safe from callbacks. `error` stays 10 s, others 4 s. Pass string
resources (or `stringResource` text) so the language switch keeps working.

### Dispensing / multi-step progress
```kotlin
WsStepProgress(steps = listOf(WsStep(label, state = Pending|Current|Done|Error, detail = null, progress = null)),
               orientation = Vertical|Horizontal)
```
Rebuild the list on every machine event. Example detail while dispensing: `detail = "2/5", progress = 0.4f`.
Connectors fill when the previous step is Done.

## 3. Navigation
`NavigationHost.kt` already uses `WsTransitions` (fade + 1/8 width slide, 250 ms emphasized, pop
reversed, none when animations are off). Do not set custom transitions per route.

## 4. Rules
Do
- Build screens with `WsScaffold` + `WsTopBar`; content padding `WsTheme.spacing.screenHorizontal`.
- One `WsButtonVariant.Primary` (preferably `Large`) per area; alternatives are Secondary/Text.
- Every tappable element >= 56dp (`WsTheme.spacing.touchMin`); primary actions 64dp.
- Show `WsLoadingSkeleton` while content loads; a bare spinner only inside a button (`loading`).
- Show `WsEmptyState` / `WsErrorState` for empty / failed lists.
- Use `WsMessenger` for transient feedback and `WsDialog` for decisions.
- Keep all existing string resources, behaviours, view-model calls and navigation routes.
- Provide a `@Preview` with Thai sample text for new composables (wrap in `WardStockTheme`).

Don't
- No `Color(0x...)`, `Colors.*`, `RoundRadius.*` (both deprecated), no raw `dp` for spacing,
  radius, touch sizes, or `tween(n)` for motion.
- No `Toast`, `AlertDialog`, `ModalBottomSheet`, `OutlinedTextField`, `Button` directly: use the
  Ws wrappers.
- No white text on `warning`; no solid semantic colors for body text (use `*Text` or containers).
- No `Icons.Default.Visibility` / extended icons (not on classpath).
- No new strings inside design-system components; components take already-localized text.
  (Internal accessibility labels live in `res/values*/ws_strings.xml`, prefix `ws_`.)

## 5. Gotchas
- Material3 1.5: dropdown anchor uses `Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)`
  (done inside `WsDropdownField`). `ModalBottomSheet` is still `@ExperimentalMaterial3Api`;
  `rememberModalBottomSheetState` is deprecated in favor of `rememberBottomSheetState` (wrapped).
- `WsDialog` and `WsBottomSheet` render in their own window: previews show layout only.
- `PasswordVisualTransformation` is deprecated in 1.5 (warning only); `isPassword` still works.
- `WsCard` is wrap-content: add `Modifier.fillMaxWidth()` for full-width rows.
- Locale: components get text from callers, so the `LocalizedAppWrapper` context applies. In
  non-composable callbacks call `messenger.show(@StringRes id)`: it resolves with the context
  captured from the screen's composition (inside the wrapper).
