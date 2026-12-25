package com.ayab.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ayab.app.ui.AyabApp
import com.ayab.app.ui.theme.AyabTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    /** Arabic text, plurals and date picker on any phone. "nu-latn" keeps digits matching the codes. */
    override fun attachBaseContext(base: Context) {
        val arabic = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag("ar-u-nu-latn")) }
        super.attachBaseContext(base.createConfigurationContext(arabic))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AyabApplication).container
        setContent { AyabTheme { AyabApp(container) } }
    }
}
