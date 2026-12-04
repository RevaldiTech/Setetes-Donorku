package com.revaldi.donorku.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.data.repository.PendonorRepository
import com.revaldi.donorku.utils.Constants
import com.revaldi.donorku.utils.Resource
import java.util.concurrent.TimeUnit

class PendonorViewModel : ViewModel() {

    private val repository = PendonorRepository()
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    val searchQuery = MutableLiveData<String>("")
    val selectedGolonganDarah = MutableLiveData<String>("Semua")

    private val _rawDaftarPendonor = MutableLiveData<Resource<List<Pendonor>>>()
    val filteredDaftarPendonor = MediatorLiveData<Resource<List<Pendonor>>>()
    private var currentSource: LiveData<Resource<List<Pendonor>>>? = null
    private var loadedUserId: String? = null

    init {
        filteredDaftarPendonor.addSource(searchQuery) { applyFilters() }
        filteredDaftarPendonor.addSource(selectedGolonganDarah) { applyFilters() }
        fetchDaftarPendonor()
    }

    fun fetchDaftarPendonor(forceRefresh: Boolean = false) {
        val currentUserId = auth.currentUser?.uid.orEmpty()
        if (!forceRefresh && currentSource != null && loadedUserId == currentUserId) {
            return
        }
        currentSource?.let { filteredDaftarPendonor.removeSource(it) }
        val source = repository.getDaftarPendonor(currentUserId)
        currentSource = source
        loadedUserId = currentUserId
        filteredDaftarPendonor.addSource(source) { resource ->
            _rawDaftarPendonor.value = resource
            applyFilters()
        }
    }

    fun hasCompleteSampleData(): Boolean {
        val currentResource = _rawDaftarPendonor.value
        return currentResource is Resource.Success && currentResource.data.count { it.isDemo } >= 10
    }

    private fun applyFilters() {
        val currentResource = _rawDaftarPendonor.value ?: return
        val query = searchQuery.value?.trim()?.lowercase() ?: ""
        val golDarah = selectedGolonganDarah.value ?: "Semua"

        if (currentResource is Resource.Success) {
            val originalList = currentResource.data
            val filtered = originalList.filter { item ->
                val matchesName = query.isEmpty() || item.nama.lowercase().contains(query)
                val matchesGolDarah = golDarah == "Semua" || item.golonganDarah.equals(golDarah, ignoreCase = true)
                matchesName && matchesGolDarah
            }
            filteredDaftarPendonor.value = Resource.Success(filtered)
        } else {
            filteredDaftarPendonor.value = currentResource
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setGolonganDarahFilter(golDarah: String) {
        selectedGolonganDarah.value = golDarah
    }

    fun tambahPendonor(pendonor: Pendonor): LiveData<Resource<Boolean>> {
        val userId = auth.currentUser?.uid.orEmpty()
        if (userId.isBlank()) return authRequiredResult()
        return repository.tambahPendonor(pendonor, userId)
    }

    fun addSampleDonors(): LiveData<Resource<Boolean>> {
        val userId = auth.currentUser?.uid.orEmpty()
        if (userId.isBlank()) return authRequiredResult()
        return repository.addSampleDonors(userId)
    }

    fun updatePendonor(pendonor: Pendonor): LiveData<Resource<Boolean>> {
        val userId = auth.currentUser?.uid.orEmpty()
        if (userId.isBlank()) return authRequiredResult()
        if (pendonor.userId != userId) return ownershipErrorResult()
        return repository.updatePendonor(pendonor, userId)
    }

    fun hapusRiwayatDonor(pendonorId: String): LiveData<Resource<Boolean>> {
        val userId = auth.currentUser?.uid.orEmpty()
        if (userId.isBlank()) return authRequiredResult()
        return repository.hapusRiwayatDonor(pendonorId, userId)
    }

    fun hapusPendonor(pendonorId: String): LiveData<Resource<Boolean>> {
        val userId = auth.currentUser?.uid.orEmpty()
        if (userId.isBlank()) return authRequiredResult()
        return repository.hapusPendonor(pendonorId, userId)
    }

    private fun authRequiredResult(): LiveData<Resource<Boolean>> =
        MutableLiveData<Resource<Boolean>>().apply {
            value = Resource.Error("Silakan login sebelum mengelola data pendonor")
        }

    private fun ownershipErrorResult(): LiveData<Resource<Boolean>> =
        MutableLiveData<Resource<Boolean>>().apply {
            value = Resource.Error("Data pendonor bukan milik akun yang sedang login")
        }

    fun isSiapDonor(tanggalDonorTerakhir: Long): Boolean {
        if (tanggalDonorTerakhir == 0L) return true
        val currentTime = System.currentTimeMillis()
        val diffInDays = TimeUnit.MILLISECONDS.toDays(currentTime - tanggalDonorTerakhir)
        return diffInDays >= Constants.DONOR_INTERVAL_DAYS
    }
}
