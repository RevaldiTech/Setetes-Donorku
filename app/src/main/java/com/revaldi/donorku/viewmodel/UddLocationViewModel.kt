package com.revaldi.donorku.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.revaldi.donorku.data.model.VerifiedUddLocation

class UddLocationViewModel : ViewModel() {

    private val _uddLocations = MutableLiveData<List<VerifiedUddLocation>>()
    val uddLocations: LiveData<List<VerifiedUddLocation>> get() = _uddLocations

    init {
        loadVerifiedLocations()
    }

    private fun loadVerifiedLocations() {
        val sampleLocations = listOf(
            VerifiedUddLocation(
                id = "udd_1",
                name = "UDD PMI Kota Lhokseumawe",
                address = "Jl. Merdeka No. 12, Keude Cunda, Muara Dua, Kota Lhokseumawe, Aceh 24351",
                phone = "(0651) 22114",
                latitude = 5.1802,
                longitude = 97.1407,
                operationalHours = "24 Jam / 08:00 - 22:00 WIB"
            ),
            VerifiedUddLocation(
                id = "udd_2",
                name = "UDD PMI Kota Banda Aceh",
                address = "Jl. T. Nyak Arief No. 83, Jeulingke, Syiah Kuala, Kota Banda Aceh, Aceh 23114",
                phone = "(0651) 7552554",
                latitude = 5.5684,
                longitude = 95.3375,
                operationalHours = "24 Jam / 08:00 - 22:00 WIB"
            ),
            VerifiedUddLocation(
                id = "udd_3",
                name = "UDD PMI Kabupaten Aceh Utara",
                address = "Jl. Medan - Banda Aceh, Lhoksukon, Kabupaten Aceh Utara, Aceh 24382",
                phone = "(0645) 43210",
                latitude = 5.0450,
                longitude = 97.2950,
                operationalHours = "08:00 - 16:00 WIB"
            ),
            VerifiedUddLocation(
                id = "udd_4",
                name = "UDD PMI Kota Langsa",
                address = "Jl. Ahmad Yani No. 5, Gampong Jawa, Langsa Kota, Kota Langsa, Aceh 24411",
                phone = "(0641) 21123",
                latitude = 4.4719,
                longitude = 97.9683,
                operationalHours = "08:00 - 20:00 WIB"
            )
        )
        _uddLocations.value = sampleLocations
    }
}
