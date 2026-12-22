package com.ayrashahid.android.presentation.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ayrashahid.android.presentation.components.AyraCard
import com.ayrashahid.android.presentation.theme.AyraAqua
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraIris
import com.ayrashahid.android.presentation.theme.AyraTextMuted
import com.ayrashahid.android.presentation.theme.AyraTextSecondary
import kotlinx.coroutines.launch

private data class OnboardingPage(val title: String, val body: String, val tag: String)

private val pages = listOf(
    OnboardingPage(
        "Meet AYRA AI",
        "Your personal female AI assistant powered by Gemini Live API and an embedded Python Brain executing directly on your Android device.",
        "HYBRID KOTLIN + PYTHON"
    ),
    OnboardingPage(
        "Real-Time Voice & Personas",
        "Converse naturally with low-latency audio streaming and switch between curated or custom female-only personas with English, Hindi, and Hinglish support.",
        "GEMINI LIVE + FEMALE STUDIO"
    ),
    OnboardingPage(
        "Local-First Offline Memory",
        "AYRA remembers your preferences, projects, and instructions locally inside Room — no cloud memory sync or tracking.",
        "OFFLINE ROOM MEMORY"
    ),
    OnboardingPage(
        "Skills, Safety & Control",
        "Automate supported Android actions like alarms, reminders, settings, and app launches with safety checks and explicit confirmation before risky tasks.",
        "PERMISSIONS & PRIVACY"
    )
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AyraBgDeep)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onFinish) {
                Text("Skip", color = AyraTextSecondary)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { idx ->
            val page = pages[idx]
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AyraCard {
                    Text(page.tag, style = MaterialTheme.typography.labelMedium, color = AyraAqua)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(page.title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(page.body, style = MaterialTheme.typography.bodyMedium, color = AyraTextSecondary)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 16.dp)) {
            repeat(pages.size) { i ->
                Box(
                    modifier = Modifier
                        .size(if (pagerState.currentPage == i) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (pagerState.currentPage == i) AyraIris else AyraTextMuted)
                )
            }
        }

        Button(
            onClick = {
                if (pagerState.currentPage < pages.lastIndex) {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                } else {
                    onFinish()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AyraIris)
        ) {
            Text(if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Continue")
        }
    }
}
