package com.example.data.remote

import com.example.data.model.Obra
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RegistroPontoRequest(
    @Json(name = "cpf") val cpf: String,
    @Json(name = "tipo") val tipo: String,
    @Json(name = "obra") val obra: String,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double,
    @Json(name = "data_hora") val dataHora: String
)

interface PontoApiService {

    @GET("lista-obras")
    suspend fun getListaObras(): List<Obra>

    @POST("receber_ponto")
    suspend fun enviarPonto(@Body request: RegistroPontoRequest): Response<Unit>

    companion object {
        private const val BASE_URL = "https://married-baked-salutary.ngrok-free.dev/"

        fun create(): PontoApiService {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val original = chain.request()
                    val requestBuilder = original.newBuilder()
                        .header("ngrok-skip-browser-warning", "pontoobra")
                        .header("Content-Type", "application/json")
                    val request = requestBuilder.build()
                    chain.proceed(request)
                }
                .addInterceptor(loggingInterceptor)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(PontoApiService::class.java)
        }
    }
}
