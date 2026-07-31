package com.example.ui.screens

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.EncryptedStorage
import com.example.data.location.LocationHelper
import com.example.data.model.Obra
import com.example.data.remote.NetworkMonitor
import com.example.data.repository.PontoRepository
import com.example.data.repository.RegistroResult
import com.example.ui.theme.ConstructionNavy
import com.example.ui.theme.PontoBlue
import com.example.ui.theme.PontoGreen
import com.example.ui.theme.PontoRed
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    encryptedStorage: EncryptedStorage,
    repository: PontoRepository,
    onNavigateToCadastrarObra: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationHelper = remember { LocationHelper(context) }
    val networkMonitor = remember { NetworkMonitor(context) }

    val usuario = remember { encryptedStorage.getUsuario() }
    val nomeUsuario = usuario?.nomeUsuario ?: "Funcionário"
    val cpfUsuario = usuario?.cpf ?: ""

    val obras by repository.obrasState.collectAsState()
    val pontosPendentesCount by repository.pontosPendentesCount.collectAsState()
    val isConnected by networkMonitor.isConnected.collectAsState(initial = networkMonitor.isCurrentlyConnected())

    var selectedObra by remember { mutableStateOf<Obra?>(null) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccessStatus by remember { mutableStateOf(true) }

    // Carregar obras e tentar sincronizar ao abrir a tela
    LaunchedEffect(Unit) {
        repository.carregarObras()
        repository.sincronizarPontosPendentes()
    }

    // Auto-sincronizar quando a conexão for restabelecida
    LaunchedEffect(isConnected) {
        if (isConnected) {
            repository.carregarObras()
            val enviados = repository.sincronizarPontosPendentes()
            if (enviados > 0) {
                Toast.makeText(context, "🔄 $enviados ponto(s) pendente(s) enviado(s)!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Selecionar primeira obra da lista por padrão se não houver seleção
    LaunchedEffect(obras) {
        if (selectedObra == null && obras.isNotEmpty()) {
            selectedObra = obras.first()
        }
    }

    val registrarPonto = { tipo: String ->
        if (selectedObra == null) {
            Toast.makeText(context, "Por favor, escolha a obra primeiro!", Toast.LENGTH_LONG).show()
        } else {
            isLoading = true
            statusMessage = null

            scope.launch {
                val location = locationHelper.getCurrentLocation()
                val lat = location?.latitude ?: 0.0
                val lng = location?.longitude ?: 0.0

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val dataHora = sdf.format(Date())

                val result = repository.registrarPonto(
                    cpf = cpfUsuario,
                    tipo = tipo,
                    obra = selectedObra!!.nome,
                    latitude = lat,
                    longitude = lng,
                    dataHora = dataHora
                )

                isLoading = false
                when (result) {
                    is RegistroResult.Sucesso -> {
                        isSuccessStatus = true
                        statusMessage = result.mensagem
                    }
                    is RegistroResult.SalvoLocalmente -> {
                        isSuccessStatus = false
                        statusMessage = result.mensagem
                    }
                    is RegistroResult.Erro -> {
                        isSuccessStatus = false
                        statusMessage = result.mensagem
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ponto de Obra",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            repository.carregarObras()
                            repository.sincronizarPontosPendentes()
                            Toast.makeText(context, "Atualizando dados...", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Atualizar",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ConstructionNavy,
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Saudação do Usuário
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ConstructionNavy),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Usuário",
                        tint = PontoBlue,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Olá $nomeUsuario!",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "CPF: $cpfUsuario",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            // Indicador de Conexão / Pontos Pendentes
            AnimatedVisibility(visible = pontosPendentesCount > 0 || !isConnected) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!isConnected) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (!isConnected) Icons.Default.CloudOff else Icons.Default.Refresh,
                            contentDescription = "Status Conexão",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (!isConnected)
                                "Sem conexão com a internet (Modo Offline)"
                            else
                                "$pontosPendentesCount registro(s) pendente(s) de envio ao servidor",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Mensagem de Status de Registro
            if (statusMessage != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSuccessStatus) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSuccessStatus) Icons.Default.CheckCircle else Icons.Default.CloudOff,
                            contentDescription = "Status",
                            tint = if (isSuccessStatus) PontoGreen else Color(0xFFD97706)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (isSuccessStatus) Color(0xFF14532D) else Color(0xFF78350F),
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // Seleção de Obra (Dropdown)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Escolha a Obra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dropdownExpanded = true }
                                .testTag("select_obra"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Construction,
                                        contentDescription = "Obra",
                                        tint = PontoBlue
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = selectedObra?.nome ?: "Nenhuma obra cadastrada",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Dropdown"
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            if (obras.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Nenhuma obra encontrada") },
                                    onClick = { dropdownExpanded = false }
                                )
                            } else {
                                obras.forEach { obra ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = obra.nome,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 18.sp
                                                )
                                                Text(
                                                    text = "Raio de verificação: ${obra.raio.toInt()}m",
                                                    fontSize = 14.sp,
                                                    color = Color.Gray
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedObra = obra
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Loading Indicator
            if (isLoading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp),
                        color = PontoBlue,
                        strokeWidth = 4.dp
                    )
                }
            }

            // Botão Verde: Registrar Entrada
            Button(
                onClick = { registrarPonto("Entrada") },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("btn_registrar_entrada"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PontoGreen
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Login,
                        contentDescription = "Entrada",
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "✅ Registrar Entrada",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Botão Vermelho: Registrar Saída
            Button(
                onClick = { registrarPonto("Saída") },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .testTag("btn_registrar_saida"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PontoRed
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Saída",
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "⏹️ Registrar Saída",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Botão Azul: Cadastrar Nova Obra
            Button(
                onClick = onNavigateToCadastrarObra,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("btn_cadastrar_obra"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PontoBlue
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AddLocationAlt,
                        contentDescription = "Nova Obra",
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "📍 Cadastrar Nova Obra",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
