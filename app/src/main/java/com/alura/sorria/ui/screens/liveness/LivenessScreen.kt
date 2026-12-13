package com.alura.sorria.ui.screens.liveness

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.alura.sorria.liveness.LivenessSession.State

/** Rota da tela na navegação. Sem espaços, porque vira parte de uma URI. */
const val LIVENESS_ROUTE = "prova_de_vida"

@Composable
fun LivenessScreen(
    viewModel: LivenessViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    // Ao sair da tela, cancela a tentativa em andamento
    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (val s = state) {
            null -> Intro(onStart = viewModel::start)
            is State.InProgress -> InProgress(s)
            State.Passed -> Result(
                icon = Icons.Outlined.CheckCircle,
                color = MaterialTheme.colorScheme.primary,
                title = "Prova de vida concluída",
                message = "Todos os gestos foram feitos ao vivo.",
                buttonText = "Fazer de novo",
                onClick = viewModel::start
            )

            is State.Failed -> Result(
                icon = Icons.Outlined.ErrorOutline,
                color = MaterialTheme.colorScheme.error,
                title = "Não passou",
                message = s.reason.message,
                buttonText = "Tentar de novo",
                onClick = viewModel::start
            )
        }
    }
}

@Composable
private fun Intro(onStart: () -> Unit) {
    Icon(
        imageVector = Icons.Outlined.Face,
        contentDescription = null,
        modifier = Modifier.size(120.dp),
        tint = MaterialTheme.colorScheme.onSurface.copy(0.6f)
    )
    Spacer(Modifier.height(16.dp))
    Title("Prova de vida")
    Spacer(Modifier.height(8.dp))
    Message(
        "Olhe para a câmera frontal e faça os gestos pedidos, um de cada vez. " +
            "Os gestos são sorteados a cada tentativa."
    )
    Spacer(Modifier.height(24.dp))
    Button(onClick = onStart) { Text("Começar") }
}

@Composable
private fun InProgress(state: State.InProgress) {
    Message("Gesto ${state.step} de ${state.total}")
    Spacer(Modifier.height(16.dp))
    Text(
        text = state.challenge.instruction,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
    Spacer(Modifier.height(24.dp))
    LinearProgressIndicator(
        progress = { state.millisLeft.toFloat() / state.stepTimeoutMillis },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(16.dp))
    Message(
        if (state.faceVisible) "Rosto detectado"
        else "Procurando o rosto… Confira se a câmera está liberada e o rosto bem iluminado."
    )
}

@Composable
private fun Result(
    icon: ImageVector,
    color: Color,
    title: String,
    message: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(120.dp),
        tint = color
    )
    Spacer(Modifier.height(16.dp))
    Title(title)
    Spacer(Modifier.height(8.dp))
    Message(message)
    Spacer(Modifier.height(24.dp))
    Button(onClick = onClick) { Text(buttonText) }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun Message(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurface.copy(0.7f)
    )
}
