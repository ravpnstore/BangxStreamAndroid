package com.bangxstream.app.data.remote

import com.bangxstream.app.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitProvider {

    /**
     * Default URL untuk Android Emulator mengakses server lokal di port 3001.
     * Untuk HP fisik / server online, ubah langsung dari tab Koleksi -> Atur Server API.
     */
    const val DEFAULT_BASE_URL = "http://10.0.2.2:3001/"

    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }
        builder.build()
    }

    private var cachedBaseUrl: String? = null
    private var cachedRetrofit: Retrofit? = null

    fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return DEFAULT_BASE_URL
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    @Synchronized
    fun getRetrofit(baseUrl: String): Retrofit {
        val normalized = normalizeBaseUrl(baseUrl)
        val existing = cachedRetrofit
        if (existing != null && cachedBaseUrl == normalized) {
            return existing
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        cachedBaseUrl = normalized
        cachedRetrofit = retrofit
        return retrofit
    }

    fun oploverzService(baseUrl: String): OploverzApiService {
        return getRetrofit(baseUrl).create(OploverzApiService::class.java)
    }
}
