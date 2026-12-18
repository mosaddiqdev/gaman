package com.mosaddiqdev.studylock

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mosaddiqdev.studylock.ui.app.StudyLockApp
import com.mosaddiqdev.studylock.ui.theme.StudyLockTheme

class MainActivity : ComponentActivity() {
    private var passRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so keep the system bar icons light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (savedInstanceState == null) passRequested = intent.getBooleanExtra(EXTRA_PASS, false)
        setContent {
            StudyLockTheme { StudyLockApp(passRequested, onPassRequestHandled = { passRequested = false }) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        passRequested = intent.getBooleanExtra(EXTRA_PASS, false)
    }

    companion object {
        const val EXTRA_PASS = "pass"
    }
}
