package com.example.astroapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.astroapp.data.AuthStore
import com.example.astroapp.ui.auth.AuthScreen
import com.example.astroapp.ui.home.AstroHomeScreen
import com.example.astroapp.ui.theme.AstroAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AstroAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val context = LocalContext.current
                    val authStore = remember { AuthStore(context) }
                    var hasSession by remember {
                        mutableStateOf(authStore.isLoggedIn() || authStore.isGuest())
                    }
                    var activeUser by remember {
                        mutableStateOf(authStore.currentUserEmail() ?: "")
                    }
                    var activeUserName by remember {
                        mutableStateOf(authStore.currentUserName() ?: "")
                    }
                    var showRegistrationDialog by remember { mutableStateOf(false) }

                    if (!hasSession) {
                        AuthScreen(
                            authStore = authStore,
                            onAuthenticated = { isRegistration ->
                                activeUser = authStore.currentUserEmail() ?: ""
                                activeUserName = authStore.currentUserName() ?: ""
                                hasSession = true
                                if (isRegistration) {
                                    showRegistrationDialog = true
                                }
                            }
                        )
                    } else {
                        AstroHomeScreen(
                            activeUser = activeUser,
                            activeUserName = activeUserName,
                            authStore = authStore,
                            onLogout = {
                                authStore.logout()
                                activeUser = ""
                                activeUserName = ""
                                showRegistrationDialog = false
                                hasSession = false
                            }
                        )
                    }

                    if (showRegistrationDialog) {
                        AlertDialog(
                            onDismissRequest = { showRegistrationDialog = false },
                            title = { Text("Kayıt başarıyla tamamlandı") },
                            text = { Text("Hesap oluşturuldu.") },
                            confirmButton = {
                                Button(onClick = { showRegistrationDialog = false }) {
                                    Text("Devam Et")
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
