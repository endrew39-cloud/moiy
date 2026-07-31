package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.data.model.Obra
import com.example.data.model.RegistroPonto
import com.example.data.model.Usuario
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class EncryptedStorage(context: Context) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val obraListType = Types.newParameterizedType(List::class.java, Obra::class.java)
    private val obraListAdapter = moshi.adapter<List<Obra>>(obraListType)
    private val pontoListType = Types.newParameterizedType(List::class.java, RegistroPonto::class.java)
    private val pontoListAdapter = moshi.adapter<List<RegistroPonto>>(pontoListType)
    private val usuarioAdapter = moshi.adapter(Usuario::class.java)

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "ponto_obra_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        Log.e("EncryptedStorage", "Erro ao inicializar EncryptedSharedPreferences, usando fallback", e)
        context.getSharedPreferences("ponto_obra_fallback_prefs", Context.MODE_PRIVATE)
    }

    fun saveUsuario(usuario: Usuario) {
        val json = usuarioAdapter.toJson(usuario)
        prefs.edit().putString(KEY_USUARIO, json).apply()
    }

    fun getUsuario(): Usuario? {
        val json = prefs.getString(KEY_USUARIO, null) ?: return null
        return try {
            usuarioAdapter.fromJson(json)
        } catch (e: Exception) {
            null
        }
    }

    fun saveObras(obras: List<Obra>) {
        val json = obraListAdapter.toJson(obras)
        prefs.edit().putString(KEY_OBRAS, json).apply()
    }

    fun getObras(): List<Obra> {
        val json = prefs.getString(KEY_OBRAS, null) ?: return emptyList()
        return try {
            obraListAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun addNovaObra(obra: Obra) {
        val atual = getObras().toMutableList()
        atual.add(obra)
        saveObras(atual)
    }

    fun getPontosPendentes(): List<RegistroPonto> {
        val json = prefs.getString(KEY_PONTOS_PENDENTES, null) ?: return emptyList()
        return try {
            pontoListAdapter.fromJson(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun savePontosPendentes(pontos: List<RegistroPonto>) {
        val json = pontoListAdapter.toJson(pontos)
        prefs.edit().putString(KEY_PONTOS_PENDENTES, json).apply()
    }

    fun addPontoPendente(ponto: RegistroPonto) {
        val atual = getPontosPendentes().toMutableList()
        atual.add(ponto)
        savePontosPendentes(atual)
    }

    fun removePontoPendente(pontoId: String) {
        val atual = getPontosPendentes().filter { it.id != pontoId }
        savePontosPendentes(atual)
    }

    fun clearUsuario() {
        prefs.edit().remove(KEY_USUARIO).apply()
    }

    companion object {
        private const val KEY_USUARIO = "key_usuario"
        private const val KEY_OBRAS = "key_obras"
        private const val KEY_PONTOS_PENDENTES = "key_pontos_pendentes"
    }
}
