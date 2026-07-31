package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.location.LocationHelper
import com.example.data.model.Obra
import com.example.data.repository.PontoRepository
import com.example.ui.components.OsmMapView
import com.example.ui.theme.ConstructionNavy
import com.example.ui.theme.PontoGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadastrarObraScreen(
    repository: PontoRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val locationHelper = remember { LocationHelper(context) }

    var nomeObra by remember { mutableStateOf("") }
    var raioMetersInput by remember { mutableStateOf("100") }

    var userLat by remember { mutableStateOf<Double?>(null) }
    var userLng by remember { mutableStateOf<Double?>(null) }

    var selectedLat by remember { mutableStateOf<Double?>(null) }
    var selectedLng by remember { mutableStateOf<Double?>(null) }

    // Obter localização do usuário ao abrir a tela e usar como ponto inicial da obra
    LaunchedEffect(Unit) {
        val loc = locationHelper.getCurrentLocation()
        if (loc != null) {
            userLat = loc.latitude
            userLng = loc.longitude
            selectedLat = loc.latitude
            selectedLng = loc.longitude
        }
    }

    val radiusMeters = raioMetersInput.toDoubleOrNull() ?: 100.0

    val handleSave = {
        val cleanNome = nomeObra.trim()
        val raioVal = raioMetersInput.toDoubleOrNull()

        if (cleanNome.isEmpty()) {
            Toast.makeText(context, "Por favor, digite o nome da obra.", Toast.LENGTH_SHORT).show()
        } else if (raioVal == null || raioVal <= 0) {
            Toast.makeText(context, "Informe um raio de verificação válido em metros.", Toast.LENGTH_SHORT).show()
        } else if (selectedLat == null || selectedLng == null) {
            Toast.makeText(context, "Toque no mapa para definir a localização da obra.", Toast.LENGTH_SHORT).show()
        } else {
            val novaObra = Obra(
                nome = cleanNome,
                latitude = selectedLat!!,
                longitude = selectedLng!!,
                raio = raioVal
            )

            repository.cadastrarNovaObra(novaObra)
            Toast.makeText(context, "✅ Obra '$cleanNome' cadastrada com sucesso!", Toast.LENGTH_SHORT).show()
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Cadastrar Obra",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar",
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
        ) {
            // Card de Formulário
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    OutlinedTextField(
                        value = nomeObra,
                        onValueChange = { nomeObra = it },
                        label = { Text("Nome da Obra", fontSize = 16.sp) },
                        placeholder = { Text("Ex: Obra Residencial Centro") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Construction, contentDescription = "Obra")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_nome_obra"),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = raioMetersInput,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 5) {
                                raioMetersInput = input
                            }
                        },
                        label = { Text("Raio de verificação (metros)", fontSize = 16.sp) },
                        placeholder = { Text("Ex: 100") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Radar, contentDescription = "Raio")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_raio_obra"),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "👉 Toque no mapa abaixo para definir o ponto da obra",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Área do Mapa
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                OsmMapView(
                    userLatitude = userLat,
                    userLongitude = userLng,
                    selectedLatitude = selectedLat,
                    selectedLongitude = selectedLng,
                    radiusMeters = radiusMeters,
                    onLocationSelected = { lat, lng ->
                        selectedLat = lat
                        selectedLng = lng
                    }
                )
            }

            // Botão Verde Inferior: Salvar Obra
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                Button(
                    onClick = { handleSave() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("btn_salvar_obra"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PontoGreen
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Salvar",
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "💾 Salvar Obra",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
