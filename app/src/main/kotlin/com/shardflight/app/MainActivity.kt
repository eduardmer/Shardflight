package com.shardflight.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import com.shardflight.designsystem.ShardflightTheme
import com.shardflight.engine.compose.LocalPlayLog
import com.shardflight.progress.keyValueStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val data = AppData(applicationContext.keyValueStore())
        val playLog = if (BuildConfig.DEBUG) PlayLogFiles(applicationContext) else null
        setContent {
            ShardflightTheme {
                CompositionLocalProvider(LocalPlayLog provides playLog) {
                    ShardflightApp(data)
                }
            }
        }
    }
}
