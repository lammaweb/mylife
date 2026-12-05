package com.mylife.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.mylife.app.ui.AppGate
import com.mylife.app.ui.theme.MyLifeTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.load(this)
        enableEdgeToEdge()
        setContent {
            MyLifeTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (AppSettings.lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
                ) { AppGate(this@MainActivity) }
            }
        }
    }
}
