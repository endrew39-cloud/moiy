package com.example.data.repository

import android.util.Log
import com.example.data.local.EncryptedStorage
import com.example.data.model.Obra
import com.example.data.model.RegistroPonto
import com.example.data.remote.PontoApiService
import com.example.data.remote.RegistroPontoRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed class RegistroResult {
    data class Sucesso(val mensagem: String) : RegistroResult()
    data class SalvoLocalmente(val mensagem: String) : RegistroResult()
    data class Erro(val mensagem: String) : RegistroResult()
}

class PontoRepository(
    private val apiService: PontoApiService,
    private val encryptedStorage: EncryptedStorage
) {

    private val _obrasState = MutableStateFlow<List<Obra>>(emptyList())
    val obrasState: StateFlow<List<Obra>> = _obrasState.asStateFlow()

    private val _pontosPendentesCount = MutableStateFlow(0)
    val pontosPendentesCount: StateFlow<Int> = _pontosPendentesCount.asStateFlow()

    init {
        updatePontosPendentesCount()
    }

    private fun updatePontosPendentesCount() {
        _pontosPendentesCount.value = encryptedStorage.getPontosPendentes().size
    }

    suspend fun carregarObras(): List<Obra> = withContext(Dispatchers.IO) {
        try {
            val remotas = apiService.getListaObras()
            if (remotas.isNotEmpty()) {
                val locais = encryptedStorage.getObras()
                // Combinar remotas com obras criadas localmente que possam não estar no servidor ainda
                val nomesRemotos = remotas.map { it.nome.lowercase() }.toSet()
                val locaisExtras = locais.filter { it.nome.lowercase() !in nomesRemotos }
                val combinadas = remotas + locaisExtras

                encryptedStorage.saveObras(combinadas)
                _obrasState.value = combinadas
                return@withContext combinadas
            }
        } catch (e: Exception) {
            Log.e("PontoRepository", "Falha ao carregar obras do servidor, usando dados locais", e)
        }

        val locais = encryptedStorage.getObras()
        _obrasState.value = locais
        locais
    }

    fun cadastrarNovaObra(obra: Obra) {
        encryptedStorage.addNovaObra(obra)
        val atualizadas = encryptedStorage.getObras()
        _obrasState.value = atualizadas
    }

    suspend fun registrarPonto(
        cpf: String,
        tipo: String,
        obra: String,
        latitude: Double,
        longitude: Double,
        dataHora: String
    ): RegistroResult = withContext(Dispatchers.IO) {
        val request = RegistroPontoRequest(
            cpf = cpf,
            tipo = tipo,
            obra = obra,
            latitude = latitude,
            longitude = longitude,
            dataHora = dataHora
        )

        try {
            val response = apiService.enviarPonto(request)
            if (response.isSuccessful) {
                return@withContext RegistroResult.Sucesso("✅ Ponto registrado com sucesso!")
            } else {
                Log.w("PontoRepository", "Servidor retornou erro ${response.code()}, salvando localmente")
            }
        } catch (e: Exception) {
            Log.e("PontoRepository", "Sem conexão ao servidor, salvando ponto localmente", e)
        }

        // Salvar localmente em caso de falha ou sem conexão
        val novoPonto = RegistroPonto(
            cpf = cpf,
            tipo = tipo,
            obra = obra,
            latitude = latitude,
            longitude = longitude,
            dataHora = dataHora,
            enviado = false
        )
        encryptedStorage.addPontoPendente(novoPonto)
        updatePontosPendentesCount()

        RegistroResult.SalvoLocalmente("⚠️ Sem conexão. Ponto salvo e será enviado quando voltar a internet.")
    }

    suspend fun sincronizarPontosPendentes(): Int = withContext(Dispatchers.IO) {
        val pendentes = encryptedStorage.getPontosPendentes()
        if (pendentes.isEmpty()) {
            updatePontosPendentesCount()
            return@withContext 0
        }

        var enviadosComSucesso = 0
        for (ponto in pendentes) {
            try {
                val request = RegistroPontoRequest(
                    cpf = ponto.cpf,
                    tipo = ponto.tipo,
                    obra = ponto.obra,
                    latitude = ponto.latitude,
                    longitude = ponto.longitude,
                    dataHora = ponto.dataHora
                )
                val response = apiService.enviarPonto(request)
                if (response.isSuccessful) {
                    encryptedStorage.removePontoPendente(ponto.id)
                    enviadosComSucesso++
                }
            } catch (e: Exception) {
                Log.e("PontoRepository", "Erro ao tentar sincronizar ponto ${ponto.id}", e)
                break // Para o loop se estiver sem conexão
            }
        }

        updatePontosPendentesCount()
        enviadosComSucesso
    }
}
