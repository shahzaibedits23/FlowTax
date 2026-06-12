package com.example.api

import com.example.data.Expense
import com.example.data.Income
import com.example.data.Invoice
import com.example.data.Mileage
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LoginRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequest(
    val email: String,
    val fullName: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val success: Boolean,
    val token: String?,
    val fullName: String?,
    val email: String?,
    val error: String?
)

@JsonClass(generateAdapter = true)
data class SyncPayload(
    val expenses: List<Expense>,
    val incomes: List<Income>,
    val invoices: List<Invoice>,
    val mileage: List<Mileage>
)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val success: Boolean,
    val expenses: List<Expense>?,
    val incomes: List<Income>?,
    val invoices: List<Invoice>?,
    val mileage: List<Mileage>?,
    val message: String?,
    val error: String?
)

interface FlowTaxApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/sync")
    suspend fun sync(
        @Header("Authorization") token: String,
        @Body payload: SyncPayload
    ): Response<SyncResponse>

    companion object {
        fun create(baseUrl: String): FlowTaxApiService {
            // Trim and ensure trailing slash
            val formattedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val moshi = com.squareup.moshi.Moshi.Builder()
                .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
                .build()

            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            return Retrofit.Builder()
                .baseUrl(formattedUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(FlowTaxApiService::class.java)
        }
    }
}
