package com.draniktt.shadowgram

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.draniktt.shadowgram.ui.AppRoot
import com.draniktt.shadowgram.ui.LocalStrings
import com.draniktt.shadowgram.ui.stringsFor
import com.draniktt.shadowgram.ui.theme.ShadowgramTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graph = (application as ShadowgramApp).graph
        setContent {
            val settings by graph.settings.values.collectAsState()
            val darkTheme = if (settings.useSystemTheme) isSystemInDarkTheme() else settings.darkTheme
            ShadowgramTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalStrings provides stringsFor()) {
                    AppRoot(graph)
                }
            }
        }
    }
}
