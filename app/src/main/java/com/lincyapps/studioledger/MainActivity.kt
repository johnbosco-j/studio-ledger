package com.lincyapps.studioledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.lincyapps.studioledger.ui.AppRoot
import com.lincyapps.studioledger.ui.LocalRepo
import com.lincyapps.studioledger.ui.theme.StudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val repo = (application as App).repo
        setContent {
            CompositionLocalProvider(LocalRepo provides repo) {
                StudioTheme { AppRoot() }
            }
        }
    }
}
