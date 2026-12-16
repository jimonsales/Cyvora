package com.cyvora.app

import android.content.Intent
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.navigation.compose.rememberNavController
import com.cyvora.app.core.designsystem.CyvoraTheme
import com.cyvora.app.core.localization.AppLocale
import com.cyvora.app.core.navigation.CyvoraNavHost
import com.cyvora.app.feature.authentication.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Provider
import javax.inject.Inject
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var supabaseProvider: Provider<SupabaseClient>

    private val authViewModel: AuthViewModel by viewModels()
    private val sharedScanContent = MutableStateFlow<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAuthLink(intent)
        handleSharedScanContent(intent)
        setContent {
            val darkTheme by authViewModel.darkTheme.collectAsState()
            val sharedContent by sharedScanContent.asStateFlow().collectAsState()
            SideEffect {
                val systemBarStyle = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = systemBarStyle,
                    navigationBarStyle = systemBarStyle,
                )
            }
            CyvoraTheme(darkTheme = darkTheme) {
                Surface {
                    CyvoraNavHost(
                        navController = rememberNavController(),
                        authViewModel = authViewModel,
                        appLanguage = AppLocale.selectedLanguage(this),
                        onAppLanguageChange = { languageTag ->
                            AppLocale.setLanguage(this, languageTag)
                            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                                recreate()
                            }
                        },
                        isConfigured = (BuildConfig.SUPABASE_URL.startsWith("https://") &&
                            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()) ||
                            BuildConfig.LARAVEL_API_URL.isNotBlank(),
                        sharedContent = sharedContent,
                        onSharedContentConsumed = { sharedScanContent.value = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAuthLink(intent)
        handleSharedScanContent(intent)
    }

    private fun handleSharedScanContent(intent: Intent?) {
        val incomingIntent = intent
        if (incomingIntent == null) {
            sharedScanContent.value = null
            return
        }
        val isSupportedShare = incomingIntent.action == Intent.ACTION_SEND &&
            incomingIntent.type == "text/plain"
        val isSelectedText = incomingIntent.action == Intent.ACTION_PROCESS_TEXT
        if (!isSupportedShare && !isSelectedText) {
            sharedScanContent.value = null
            return
        }

        val text = if (isSelectedText) {
            incomingIntent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
        } else {
            incomingIntent.getCharSequenceExtra(Intent.EXTRA_TEXT)
        }?.toString()?.trim()
        sharedScanContent.value = text?.takeIf(String::isNotBlank)
    }

    private fun handleAuthLink(intent: Intent?) {
        if (intent?.data?.scheme == "cyvora" &&
            intent.data?.host == "auth-callback"
        ) {
            if (BuildConfig.SUPABASE_URL.startsWith("https://") &&
                BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
            ) {
                val isRecovery = intent.data?.getQueryParameter("type") == "recovery"
                supabaseProvider.get().handleDeeplinks(
                    intent = intent,
                    onSessionSuccess = { authViewModel.onAuthDeepLink(isRecovery) },
                    onError = { authViewModel.onAuthDeepLinkFailure() },
                )
            }
        }
    }
}
