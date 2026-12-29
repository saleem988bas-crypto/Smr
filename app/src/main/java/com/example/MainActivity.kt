package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AiViewModel
import com.example.ui.AuthScreen
import com.example.ui.MainDashboardScreen
import com.example.ui.OrderViewModel
import com.example.ui.theme.MyApplicationTheme
import com.example.util.AppCheckHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mandatory App Check initialization for Firebase AI Logic
        AppCheckHelper.configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isSignedIn by remember {
                        mutableStateOf(Firebase.auth.currentUser != null)
                    }

                    val orderViewModel: OrderViewModel = viewModel()
                    val aiViewModel: AiViewModel = viewModel()

                    if (!isSignedIn) {
                        AuthScreen(
                            onSignedIn = { isSignedIn = true }
                        )
                    } else {
                        MainDashboardScreen(
                            orderViewModel = orderViewModel,
                            aiViewModel = aiViewModel,
                            onSignOut = { isSignedIn = false }
                        )
                    }
                }
            }
        }
    }
}
