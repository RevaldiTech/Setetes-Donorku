package com.revaldi.donorku.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class IdentityCodeRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun loadIdentifier(isRegistration: Boolean, onResult: (Result<String?>) -> Unit) {
        val userId = auth.currentUser?.uid
        if (userId.isNullOrBlank()) {
            onResult(Result.failure(IllegalStateException("Login diperlukan untuk memuat kode akun.")))
            return
        }

        val collectionName = if (isRegistration) "pendaftaran" else "pendonor"
        firestore.collection(collectionName)
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val selected = snapshot.documents
                    .filter { it.getBoolean("cardEnabled") != false }
                    .maxByOrNull { document ->
                        document.getTimestamp("createdAt")?.toDate()?.time
                            ?: document.getLong("tanggalDonorTerakhir")
                            ?: 0L
                    }
                onResult(Result.success(selected?.id))
            }
            .addOnFailureListener { error -> onResult(Result.failure(error)) }
    }
}
