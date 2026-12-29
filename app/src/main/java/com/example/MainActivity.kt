package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.WardFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.ui.WardFlowApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.performSignOut
import com.example.ui.theme.WardFlowTheme
import com.example.viewmodel.WardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute BEFORE setContent() / any Firebase AI Logic or Firestore call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose {
                    Firebase.auth.removeAuthStateListener(listener)
                }
            }

            val user = currentUser
            if (user == null) {
                WardFlowTheme(darkTheme = false) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                }
            } else {
                key(user.uid) {
                    val vm: WardViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                WardViewModel(
                                    repository = WardFirestoreRepository(applicationContext)
                                )
                            }
                        }
                    )
                    WardFlowApp(
                        viewModel = vm,
                        onSignOut = {
                            performSignOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onDone = { currentUser = null }
                            )
                        }
                    )
                }
            }
        }
    }
}
