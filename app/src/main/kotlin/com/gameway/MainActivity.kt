package com.gameway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.gameway.presentation.navigation.AppNavigation
import com.gameway.presentation.theme.FindWayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 安裝官方 SplashScreen：在 Activity 啟動時立即顯示 Theme.FindWay.Splash 主題，
        // 並在 Compose 內容就緒後自動移除。取代舊版自製 SplashScreen Composable 的冷啟動白屏問題。
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { FindWayTheme { AppNavigation() } }
    }
}
