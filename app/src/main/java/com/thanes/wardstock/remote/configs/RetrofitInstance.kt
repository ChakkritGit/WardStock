package com.thanes.wardstock.remote.configs

import com.thanes.wardstock.data.viewModel.TokenHolder
import com.thanes.wardstock.remote.api.services.ApiService
import com.thanes.wardstock.utils.BaseURL
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {
  // One shared client (connection pool + dispatcher); the auth client derives from it.
  private val baseClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  private fun buildApi(client: OkHttpClient): ApiService =
    Retrofit.Builder()
      .baseUrl(BaseURL)
      .client(client)
      .addConverterFactory(GsonConverterFactory.create())
      .build()
      .create(ApiService::class.java)

  val api: ApiService by lazy { buildApi(baseClient) }

  private val authApi: ApiService by lazy {
    buildApi(baseClient.newBuilder().addInterceptor(AuthInterceptor()).build())
  }

  // Token is read per request by AuthInterceptor, so a single cached instance is safe.
  fun createApiWithAuth(): ApiService = authApi
}

class AuthInterceptor : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val token = TokenHolder.token.orEmpty()

    val request = if (token.isNotEmpty()) {
      chain.request().newBuilder()
        .addHeader("Authorization", "Bearer $token")
        .build()
    } else {
      chain.request()
    }

    return chain.proceed(request)
  }
}
