package com.ayrashahid.android.presentation.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.core.di.AppContainer
import com.ayrashahid.android.domain.model.OrbState
import com.ayrashahid.android.presentation.components.AyraOrb
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import com.ayrashahid.android.python_engine.PythonEngineState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(
    container: AppContainer,
    onNavigate: (completedOnboarding: Boolean) -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }
    val pyState by container.pythonRuntime.state.collectAsState()

    LaunchedEffect(Unit) {
        scale.animateTo(1f, animationSpec = tween(750))
        alpha.animateTo(1f, animationSpec = tween(550))
        delay(800)
        val settings = container.preferences.settingsFlow.first()
        onNavigate(settings.onboardingCompleted)
    }

    val statusText = when (val s = pyState) {
        is PythonEngineState.Uninitialized -> "Initializing AYRA local runtime..."
        is PythonEngineState.Starting -> "Booting embedded Python AI Brain..."
        is PythonEngineState.Ready -> "Python ${s.pythonVersion} ready · ${s.skillsCount} skills"
        is PythonEngineState.Failed -> "Python warning: ${s.errorMessage.take(60)}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AyraBgDeep, AyraIris.copy(alpha = 0.14f), AyraBgDeep))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
        ) {
            AyraOrb(state = OrbState.CONNECTING, amplitude = 0.25f, size = 180.dp)
            Spacer(modifier = Modifier.height(16.dp))
            Text("AYRA AI", style = MaterialTheme.typography.displaySmall, color = AyraAqua)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Personal Female AI Assistant", style = MaterialTheme.typography.bodySmall, color = AyraTextSecondary)
            Spacer(modifier = Modifier.height(28.dp))
            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = AyraIris, strokeWidth = 2.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(statusText, style = MaterialTheme.typography.labelMedium, color = AyraTextSecondary)
        }
    }
}
