package com.revaldi.donorku.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.revaldi.donorku.utils.Resource

class AuthRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun login(email: String, password: String): LiveData<Resource<FirebaseUser>> {
        val result = MutableLiveData<Resource<FirebaseUser>>()
        result.value = Resource.Loading

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        result.value = Resource.Success(user)
                    } else {
                        result.value = Resource.Error("User tidak ditemukan")
                    }
                } else {
                    val errorMessage = task.exception?.localizedMessage ?: "Login gagal. Periksa email dan password Anda."
                    result.value = Resource.Error(errorMessage, task.exception)
                }
            }

        return result
    }

    fun register(nama: String, email: String, password: String): LiveData<Resource<FirebaseUser>> {
        val result = MutableLiveData<Resource<FirebaseUser>>()
        result.value = Resource.Loading

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(nama)
                            .build()

                        user.updateProfile(profileUpdates).addOnCompleteListener {
                            result.value = Resource.Success(user)
                        }
                    } else {
                        result.value = Resource.Error("Gagal mendaftarkan akun")
                    }
                } else {
                    val errorMessage = task.exception?.localizedMessage ?: "Registrasi gagal. Coba lagi."
                    result.value = Resource.Error(errorMessage, task.exception)
                }
            }

        return result
    }

    fun logout() {
        auth.signOut()
    }

    fun getCurrentUser(): FirebaseUser? {
        return auth.currentUser
    }
}