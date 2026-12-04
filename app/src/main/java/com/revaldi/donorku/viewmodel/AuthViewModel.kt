package com.revaldi.donorku.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseUser
import com.revaldi.donorku.data.repository.AuthRepository
import com.revaldi.donorku.utils.Resource

class AuthViewModel : ViewModel() {

    private val repository = AuthRepository()

    fun login(email: String, password: String): LiveData<Resource<FirebaseUser>> {
        return repository.login(email, password)
    }

    fun register(nama: String, email: String, password: String): LiveData<Resource<FirebaseUser>> {
        return repository.register(nama, email, password)
    }

    fun logout() {
        repository.logout()
    }

    fun getCurrentUser(): FirebaseUser? {
        return repository.getCurrentUser()
    }

    fun isLoggedIn(): Boolean {
        return repository.getCurrentUser() != null
    }
}