package com.shardflight.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shardflight.designsystem.ShardflightTheme
import com.shardflight.progress.keyValueStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val data = AppData(applicationContext.keyValueStore())
        setContent {
            ShardflightTheme {
                ShardflightApp(data)
            }
        }
    }
}
