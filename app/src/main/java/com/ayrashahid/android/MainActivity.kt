package com.ayrashahid.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.ayrashahid.android.navigation.AyraNavGraph
import com.ayrashahid.android.presentation.theme.AyraBgDeep
import com.ayrashahid.android.presentation.theme.AyraTheme
import com.ayrashahid.android.presentation.viewmodel.MainSessionController

class MainActivity : ComponentActivity() {

    private lateinit var sessionController: MainSessionController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AyraApplication).container
        sessionController = MainSessionController(applicationContext, container)

        setContent {
            AyraTheme {
                Surface(
                    color = AyraBgDeep,
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    AyraNavGraph(
                        container = container,
                        sessionController = sessionController
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        if (::sessionController.isInitialized) {
            sessionController.release()
        }
        super.onDestroy()
    }
}
