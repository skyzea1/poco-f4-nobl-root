package com.rootmypoco.munch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.rootmypoco.munch.ui.RootMyPocoApp

/** RootMyPoco controller entry point. The M3 Bloom UI lives in ui/ and talks to the verified native helper only through Shizuku. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RootMyPocoApp() }
    }
}
