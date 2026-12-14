
package com.chorly.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.chorly.app.data.auth.TokenStorage
import com.chorly.app.navigation.AppNavHost
import com.chorly.app.ui.theme.ChorlyTheme
import dagger.hilt.android.AndroidEntryPoint
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStorage: TokenStorage

    @Inject
    lateinit var httpClient: HttpClient

    private var authCompleted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.argb(180, 255, 255, 255),
                android.graphics.Color.argb(180, 255, 255, 255)
            )
        )

        handleAuthLink(intent)

        setContent {
            ChorlyTheme {
                AppNavHost(
                    authCompleted = authCompleted,
                    onAuthHandled = { authCompleted = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthLink(intent)
    }

    private fun handleAuthLink(intent: Intent?) {
        val fragment = intent?.data?.fragment ?: return

        val parameters = Uri.parse("https://chorly.local/?$fragment")

        val accessToken = parameters.getQueryParameter("accessToken")
        val refreshToken = parameters.getQueryParameter("refreshToken")

        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
            return
        }

        authCompleted = false

        lifecycleScope.launch {
            try {
                // Сохраняем токены нового аккаунта.
                tokenStorage.saveTokens(
                    accessToken = accessToken,
                    refreshToken = refreshToken
                )

                // Удаляем старые токены из кэша Ktor.
                httpClient.authProvider<BearerAuthProvider>()?.clearToken()

                if (this@MainActivity.intent === intent) {
                    setIntent(Intent(intent).setData(null))
                }

                // Сообщаем навигации об успешной авторизации.
                authCompleted = true

            } catch (exception: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    "Не удалось сохранить данные входа",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
