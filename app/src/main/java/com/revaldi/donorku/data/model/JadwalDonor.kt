package com.revaldi.donorku.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class JadwalDonor(
    val id: String,
    val nama: String,
    val penyelenggara: String,
    val lokasi: String,
    val alamat: String,
    val sumber: String,
    val mulai: Date,
    val selesai: Date,
    val personal: Boolean
) {
    companion object {
        fun from(document: DocumentSnapshot, personal: Boolean = false): JadwalDonor? {
            val data = document.data ?: return null
            val mulai = (data["startAt"] as? Timestamp)?.toDate()
                ?: (data["startAt"] as? Date) ?: return null
            val selesai = (data["endAt"] as? Timestamp)?.toDate()
                ?: (data["endAt"] as? Date) ?: return null
            return JadwalDonor(
                document.id,
                data["title"] as? String ?: return null,
                data["organizer"] as? String ?: return null,
                data["locationName"] as? String ?: return null,
                data["locationAddress"] as? String ?: return null,
                data["source"] as? String ?: return null,
                mulai,
                selesai,
                personal
            )
        }

        fun date(date: Date): String = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
        fun time(date: Date): String = SimpleDateFormat("HH.mm", Locale("id", "ID")).format(date)
    }
}
