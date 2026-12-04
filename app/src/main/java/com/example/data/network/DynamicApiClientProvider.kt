package com.example.data.network

import com.example.data.crypto.ApiUrlValidator
import com.example.data.crypto.UrlValidationResult
import com.example.data.model.ApiErrorResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class DynamicApiClientProvider {

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(ApiErrorResponse::class.java)
    private var cachedApiKey: String? = null
    private var cachedApi: GoBillingLicenseApi? = null

    fun buildActionUrl(rawEndpointUrl: String, action: String): Result<String> {
        val validation = ApiUrlValidator.validate(rawEndpointUrl)
        if (validation is UrlValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }
        val clean = (validation as UrlValidationResult.Valid).endpointUrl
        val sep = if (clean.contains("?")) "&" else "?"
        return Result.success("$clean${sep}action=$action")
    }

    @Synchronized
    fun getApi(apiKey: String): GoBillingLicenseApi {
        val existing = cachedApi
        if (existing != null && cachedApiKey == apiKey) {
            return existing
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("X-API-Key")
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                if (apiKey.isNotBlank()) {
                    val trimmed = apiKey.trim()
                    builder.header("Authorization", "Bearer $trimmed")
                    builder.header("X-API-Key", trimmed)
                }
                chain.proceed(builder.build())
            }
            .addInterceptor(logging)
            .build()

        val api = Retrofit.Builder()
            .baseUrl("https://localhost/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoBillingLicenseApi::class.java)

        cachedApiKey = apiKey
        cachedApi = api
        return api
    }

    fun <T> extractErrorMessage(response: Response<T>): String {
        val raw = try { response.errorBody()?.string() } catch (_: Exception) { null }
        val parsed = if (!raw.isNullOrBlank()) {
            try { errorAdapter.fromJson(raw) } catch (_: Exception) { null }
        } else null
        val detail = parsed?.message?.takeIf { it.isNotBlank() }

        return when (response.code()) {
            401, 403 -> detail ?: "Token API ditolak (${response.code()})."
            404 -> detail ?: "Endpoint api.php tidak ditemukan (404)."
            409 -> detail ?: "Kode lisensi sudah terdaftar di MySQL."
            in 500..599 -> detail ?: "Error server / database MySQL (${response.code()})."
            else -> detail ?: "Gagal dengan kode HTTP ${response.code()}."
        }
    }
}
