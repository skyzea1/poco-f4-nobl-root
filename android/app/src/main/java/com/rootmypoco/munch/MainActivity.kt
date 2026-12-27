package com.rootmypoco.munch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rootmypoco.munch.ui.RootMyPocoApp

/** RootMyPoco controller entry point using Material 3 Expressive adaptive layout and edge-to-edge insets. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RootMyPocoApp() }
    }
}
