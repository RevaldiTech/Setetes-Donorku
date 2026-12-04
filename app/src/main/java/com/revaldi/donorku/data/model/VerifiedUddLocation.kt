package com.revaldi.donorku.data.model

data class VerifiedUddLocation(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val operationalHours: String = ""
)
