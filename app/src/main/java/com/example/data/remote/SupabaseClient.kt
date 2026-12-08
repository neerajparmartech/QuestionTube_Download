package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object SupabaseClient {

    private val flexibleStringAdapter: JsonAdapter<String> = object : JsonAdapter<String>() {
        override fun fromJson(reader: JsonReader): String? {
            return when (reader.peek()) {
                JsonReader.Token.NULL -> reader.nextNull()
                JsonReader.Token.BOOLEAN -> reader.nextBoolean().toString()
                else -> reader.nextString()
            }
        }

        override fun toJson(writer: JsonWriter, value: String?) {
            writer.value(value)
        }
    }.nullSafe()

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(String::class.java, flexibleStringAdapter)
            .build()
    }

    private val supabaseHeadersInterceptor = Interceptor { chain ->
        val original = chain.request()
        val requestBuilder = original.newBuilder()
            .header("apikey", SupabaseConfig.anonKey)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")

        // Only send anonKey as Bearer token if it's a legacy JWT (eyJ...).
        // New sb_publishable_... keys must only be sent in the apikey header.
        if (original.header("Authorization") == null && SupabaseConfig.isJwtAnonKey) {
            requestBuilder.header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
        }
        chain.proceed(requestBuilder.build())
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            redactHeader("apikey")
            redactHeader("Authorization")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        OkHttpClient.Builder()
            .addInterceptor(supabaseHeadersInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val api: SupabaseApi by lazy {
        Retrofit.Builder()
            .baseUrl(SupabaseConfig.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseApi::class.java)
    }

    fun parseErrorMessage(rawBody: String?, fallback: String): String {
        if (rawBody.isNullOrBlank()) return fallback
        return runCatching {
            val adapter = moshi.adapter(SupabaseErrorDto::class.java)
            val parsed = adapter.fromJson(rawBody)
            parsed?.errorDescription?.takeIf { it.isNotBlank() }
                ?: parsed?.message?.takeIf { it.isNotBlank() }
                ?: parsed?.msg?.takeIf { it.isNotBlank() }
                ?: parsed?.error?.takeIf { it.isNotBlank() }
                ?: fallback
        }.getOrDefault(fallback)
    }
}
