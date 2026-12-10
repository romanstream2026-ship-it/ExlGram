package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.data.ExlgramRepository
import com.example.data.LocalPrefsManager
import com.example.ui.screens.ExlgramMainApp
import com.example.ui.theme.ExlgramTheme
import com.example.ui.viewmodel.ExlgramViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExlgramRoot()
        }
    }
}

@Composable
fun ExlgramRoot(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        ExlgramTheme {
            AuthScreen(
                onAuthSuccess = {
                    // AuthStateListener updates currentUser reactively
                }
            )
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: ExlgramViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        runCatching {
                            db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(
                                    PersistentCacheSettings.newBuilder()
                                        .setSizeBytes(48L * 1024L * 1024L)
                                        .build()
                                )
                                .build()
                        }
                        ExlgramViewModel(
                            repository = ExlgramRepository(db, Firebase.auth),
                            localPrefs = LocalPrefsManager(app),
                            currentUserId = uid,
                            firebaseUser = Firebase.auth.currentUser
                        )
                    }
                }
            )

            val settings by viewModel.userSettings.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner, uid) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> viewModel.setOnlineStatus(true)
                        Lifecycle.Event.ON_STOP -> viewModel.setOnlineStatus(false)
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            ExlgramTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                ExlgramMainApp(
                    viewModel = viewModel,
                    onSignedOut = {
                        // AuthStateListener reacts automatically on signOut()
                    }
                )
            }
        }
    }
}
