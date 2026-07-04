package com.example.pc2calderon24100471

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    var currentUser = mutableStateOf<FirebaseUser?>(auth.currentUser)
        private set

    var errorMessage = mutableStateOf<String?>(null)
        private set

    var isLoading = mutableStateOf(false)
        private set

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage.value = "Completa correo y contraseña"
            return
        }

        isLoading.value = true
        errorMessage.value = null

        viewModelScope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await2()
                currentUser.value = auth.currentUser
            } catch (e: Exception) {
                errorMessage.value = "Error: ${e.localizedMessage}"
            } finally {
                isLoading.value = false
            }
        }
    }

    fun logout() {
        auth.signOut()
        currentUser.value = null
    }
}

// Pequeña extensión para poder usar await() con las tareas de Firebase
private suspend fun <T> com.google.android.gms.tasks.Task<T>.await2(): T = this.await()