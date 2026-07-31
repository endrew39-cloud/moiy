package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import java.util.UUID

@JsonClass(generateAdapter = true)
data class RegistroPonto(
    @Json(name = "id") val id: String = UUID.randomUUID().toString(),
    @Json(name = "cpf") val cpf: String,
    @Json(name = "tipo") val tipo: String, // "Entrada" ou "Saída"
    @Json(name = "obra") val obra: String,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double,
    @Json(name = "data_hora") val dataHora: String,
    @Json(name = "enviado") val enviado: Boolean = false
)
