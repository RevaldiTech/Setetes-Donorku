package com.revaldi.donorku.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.utils.Constants
import com.revaldi.donorku.utils.Resource

class PendonorRepository {

    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val pendonorCollection = firestore.collection(Constants.COLLECTION_PENDONOR)

    fun getDaftarPendonor(userId: String): LiveData<Resource<List<Pendonor>>> {
        val result = MutableLiveData<Resource<List<Pendonor>>>()
        result.value = Resource.Loading

        if (userId.isBlank()) {
            result.value = Resource.Success(emptyList())
            return result
        }

        pendonorCollection
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    result.value = Resource.Error(error.localizedMessage ?: "Gagal memuat data pendonor", error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val listPendonor = snapshot.documents.mapNotNull { doc ->
                        val item = doc.toObject(Pendonor::class.java)
                        item?.id = doc.id
                        item
                    }.sortedBy { it.nama.lowercase(Locale.forLanguageTag("id-ID")) }
                    result.value = Resource.Success(listPendonor)
                } else {
                    result.value = Resource.Success(emptyList())
                }
            }

        return result
    }

    fun tambahPendonor(pendonor: Pendonor, userId: String): LiveData<Resource<Boolean>> {
        val result = MutableLiveData<Resource<Boolean>>()
        result.value = Resource.Loading

        if (userId.isBlank()) {
            result.value = Resource.Error("Silakan login sebelum menyimpan data pendonor")
            return result
        }

        val docRef = pendonorCollection.document()

        val ownedPendonor = pendonor.copy(id = docRef.id, userId = userId)
        val payload = hashMapOf<String, Any>(
            "nama" to ownedPendonor.nama,
            "golonganDarah" to ownedPendonor.golonganDarah,
            "rhesus" to ownedPendonor.rhesus,
            "noHp" to ownedPendonor.noHp,
            "kecamatan" to ownedPendonor.kecamatan,
            "tanggalDonorTerakhir" to ownedPendonor.tanggalDonorTerakhir,
            "fotoUri" to ownedPendonor.fotoUri,
            "userId" to userId,
            "isDemo" to false,
            "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
        )
        docRef.set(payload)
            .addOnSuccessListener {
                result.value = Resource.Success(true)
            }
            .addOnFailureListener { e ->
                result.value = Resource.Error(e.localizedMessage ?: "Gagal menambah data pendonor", e)
            }

        return result
    }

    fun addSampleDonors(userId: String): LiveData<Resource<Boolean>> {
        val result = MutableLiveData<Resource<Boolean>>(Resource.Loading)
        if (userId.isBlank()) {
            result.value = Resource.Error("Silakan login sebelum menambahkan data contoh")
            return result
        }

        val samples = listOf(
            SampleDonor("Muhammad Revaldi", "A", "+", "081264245946", "Kec. Samudera", 12, 11, 2026),
            SampleDonor("Cut Putri Nabila", "O", "+", "085277182910", "Kec. Banda Sakti", 20, 11, 2026),
            SampleDonor("Teuku Rizki Maulana", "B", "+", "082361094821", "Kec. Lhoksukon", 5, 10, 2026),
            SampleDonor("Siti Rahmawati", "AB", "+", "081370441298", "Kec. Dewantara", 18, 9, 2026),
            SampleDonor("Fadhlurrahman", "O", "-", "085360119283", "Kec. Syamtalira Aron", 28, 11, 2026),
            SampleDonor("Nurul Aini", "A", "-", "082274901234", "Kec. Muara Satu", 14, 10, 2026),
            SampleDonor("Zulfikar Hasan", "B", "-", "081269883412", "Kec. Tanah Luas", 2, 11, 2026),
            SampleDonor("Maulida Sari", "AB", "-", "085261904511", "Kec. Blang Mangat", 25, 9, 2026),
            SampleDonor("Rahmat Hidayat", "O", "+", "082165789012", "Kec. Peusangan", 1, 12, 2026),
            SampleDonor("Intan Permata", "B", "+", "081362348765", "Kec. Kutablang", 10, 11, 2026)
        )

        pendonorCollection.whereEqualTo("userId", userId)
            .whereEqualTo("isDemo", true)
            .get()
            .addOnSuccessListener { existing ->
                if (existing.documents.size >= samples.size) {
                    result.value = Resource.Success(false)
                    return@addOnSuccessListener
                }

                val batch = firestore.batch()
                samples.forEachIndexed { index, sample ->
                    val dateMillis = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"), Locale.forLanguageTag("id-ID"))
                        .apply {
                            clear()
                            set(sample.year, sample.month - 1, sample.day, 12, 0, 0)
                        }
                        .timeInMillis
                    val document = pendonorCollection.document("contoh_${userId}_${index + 1}")
                    batch.set(document, mapOf(
                        "nama" to sample.name,
                        "golonganDarah" to sample.bloodType,
                        "rhesus" to sample.rhesus,
                        "noHp" to sample.phone,
                        "kecamatan" to sample.district,
                        "tanggalDonorTerakhir" to dateMillis,
                        "fotoUri" to "",
                        "userId" to userId,
                        "isDemo" to true,
                        "cardEnabled" to true,
                        "createdAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                    ))
                }
                batch.commit()
                    .addOnSuccessListener { result.value = Resource.Success(true) }
                    .addOnFailureListener { error ->
                        result.value = Resource.Error(error.localizedMessage ?: "Gagal menulis data contoh.", error)
                    }
            }
            .addOnFailureListener { error ->
                result.value = Resource.Error(error.localizedMessage ?: "Gagal memeriksa data contoh.", error)
            }
        return result
    }

    private data class SampleDonor(
        val name: String,
        val bloodType: String,
        val rhesus: String,
        val phone: String,
        val district: String,
        val day: Int,
        val month: Int,
        val year: Int
    )

    fun updatePendonor(pendonor: Pendonor, userId: String): LiveData<Resource<Boolean>> {
        val result = MutableLiveData<Resource<Boolean>>()
        result.value = Resource.Loading

        if (userId.isBlank()) {
            result.value = Resource.Error("Silakan login sebelum memperbarui data pendonor")
            return result
        }
        if (pendonor.id.isBlank()) {
            result.value = Resource.Error("ID Pendonor tidak ditemukan")
            return result
        }
        if (pendonor.userId != userId) {
            result.value = Resource.Error("Data pendonor bukan milik akun yang sedang login")
            return result
        }

        val docRef = pendonorCollection.document(pendonor.id)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            if (!snapshot.exists() || snapshot.getString("userId") != userId) {
                throw SecurityException("Data pendonor bukan milik akun yang sedang login")
            }
            transaction.set(docRef, pendonor.copy(userId = userId))
            true
        }.addOnSuccessListener {
            result.value = Resource.Success(true)
        }.addOnFailureListener { e ->
            result.value = Resource.Error(e.localizedMessage ?: "Gagal memperbarui data pendonor", e)
        }

        return result
    }

    fun hapusRiwayatDonor(pendonorId: String, userId: String): LiveData<Resource<Boolean>> {
        val result = MutableLiveData<Resource<Boolean>>()
        result.value = Resource.Loading

        if (userId.isBlank() || pendonorId.isBlank()) {
            result.value = Resource.Error("Data riwayat tidak valid atau sesi login berakhir")
            return result
        }

        val docRef = pendonorCollection.document(pendonorId)
        // A direct single-document update avoids requiring transaction read access.
        // Firestore Security Rules must still enforce owner-only updates on this field.
        docRef.update("tanggalDonorTerakhir", 0L)
            .addOnSuccessListener {
            result.value = Resource.Success(true)
        }.addOnFailureListener { e ->
            val message = if (e is com.google.firebase.firestore.FirebaseFirestoreException &&
                e.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
            ) {
                "Firestore menolak perubahan riwayat. Aturan Firestore perlu mengizinkan pemilik akun memperbarui tanggal donor terakhir."
            } else e.localizedMessage ?: "Gagal menghapus riwayat donor"
            result.value = Resource.Error(message, e)
        }

        return result
    }

    fun hapusPendonor(pendonorId: String, userId: String): LiveData<Resource<Boolean>> {
        val result = MutableLiveData<Resource<Boolean>>()
        result.value = Resource.Loading

        if (userId.isBlank()) {
            result.value = Resource.Error("Silakan login sebelum menghapus data pendonor")
            return result
        }
        if (pendonorId.isBlank()) {
            result.value = Resource.Error("ID Pendonor tidak ditemukan")
            return result
        }

        val docRef = pendonorCollection.document(pendonorId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            if (!snapshot.exists() || snapshot.getString("userId") != userId) {
                throw SecurityException("Data pendonor bukan milik akun yang sedang login")
            }
            transaction.delete(docRef)
            true
        }.addOnSuccessListener {
            result.value = Resource.Success(true)
        }.addOnFailureListener { e ->
            result.value = Resource.Error(e.localizedMessage ?: "Gagal menghapus data pendonor", e)
        }

        return result
    }
}
