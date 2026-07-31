package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Usuario(
    val cpf: String,
    val nomeUsuario: String = "Funcionário",
    val funcaoUsuario: String = "Geral"
)
