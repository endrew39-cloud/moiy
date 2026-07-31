package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.data.local.EncryptedStorage
import com.example.data.model.Usuario
import com.example.security.BiometricAuthHelper
import com.example.ui.theme.ConstructionNavy
import com.example.ui.theme.ConstructionNavyLight
import com.example.ui.theme.PontoBlue
import com.example.ui.theme.PontoGreen

@Composable
fun LoginScreen(
    encryptedStorage: EncryptedStorage,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    var cpfInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val biometricHelper = remember { BiometricAuthHelper(context) }
    val savedUsuario = remember { encryptedStorage.getUsuario() }

    // Pre-fill CPF if existing saved usuario
    LaunchedEffect(Unit) {
        if (savedUsuario != null && savedUsuario.cpf.isNotEmpty()) {
            cpfInput = savedUsuario.cpf
        }
    }

    val handleLogin = {
        val cleanCpf = cpfInput.replace(Regex("[^0-9]"), "")
        if (cleanCpf.isEmpty()) {
            errorMessage = "Por favor, informe seu CPF."
        } else if (cleanCpf.length < 11) {
            errorMessage = "CPF deve conter 11 dígitos."
        } else {
            errorMessage = null
            val usuario = Usuario(
                cpf = cleanCpf,
                nomeUsuario = "Funcionário",
                funcaoUsuario = "Geral"
            )
            encryptedStorage.saveUsuario(usuario)
            onLoginSuccess()
        }
    }

    val triggerBiometric = {
        val activity = context as? FragmentActivity
        if (activity != null && biometricHelper.isBiometricAvailable()) {
            biometricHelper.promptBiometric(
                activity = activity,
                onSuccess = {
                    val targetCpf = if (cpfInput.length == 11) cpfInput else (savedUsuario?.cpf ?: "00000000000")
                    val usuario = Usuario(
                        cpf = targetCpf,
                        nomeUsuario = "Funcionário",
                        funcaoUsuario = "Geral"
                    )
                    encryptedStorage.saveUsuario(usuario)
                    onLoginSuccess()
                },
                onError = { err ->
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            )
        } else {
            handleLogin()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ConstructionNavy)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App Badge/Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ConstructionNavyLight),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Acesso",
                    tint = PontoBlue,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Acesso ao Sistema",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Ponto de Obra",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Input Form Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Informe seu CPF para continuar",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = cpfInput,
                    onValueChange = { input ->
                        val digits = input.filter { it.isDigit() }
                        if (digits.length <= 11) {
                            cpfInput = digits
                            errorMessage = null
                        }
                    },
                    label = { Text("CPF (apenas números)", fontSize = 16.sp) },
                    placeholder = { Text("Ex: 12345678901") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = "CPF Icon"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_cpf"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = errorMessage != null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PontoBlue,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = {
                        if (biometricHelper.isBiometricAvailable()) {
                            triggerBiometric()
                        } else {
                            handleLogin()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("btn_acessar"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PontoBlue
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Biometria",
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                    Text(
                        text = "Acessar / Entrar com Biometria",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
