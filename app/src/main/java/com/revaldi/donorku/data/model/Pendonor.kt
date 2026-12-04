package com.revaldi.donorku.data.model

import android.os.Parcel
import android.os.Parcelable
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.PropertyName

data class Pendonor(
    @DocumentId
    var id: String = "",
    var nama: String = "",
    var golonganDarah: String = "",
    var rhesus: String = "",
    var noHp: String = "",
    var kecamatan: String = "",
    var tanggalDonorTerakhir: Long = 0L,
    var userId: String = "",
    var fotoUri: String = "",
    var cardEnabled: Boolean = true,
    @get:PropertyName("isDemo")
    @set:PropertyName("isDemo")
    var isDemo: Boolean = false
) : Parcelable {

    constructor(parcel: Parcel) : this(
        id = parcel.readString() ?: "",
        nama = parcel.readString() ?: "",
        golonganDarah = parcel.readString() ?: "",
        rhesus = parcel.readString() ?: "",
        noHp = parcel.readString() ?: "",
        kecamatan = parcel.readString() ?: "",
        tanggalDonorTerakhir = parcel.readLong(),
        userId = parcel.readString() ?: "",
        fotoUri = parcel.readString() ?: "",
        cardEnabled = if (parcel.dataAvail() > 0) parcel.readByte() != 0.toByte() else true,
        isDemo = if (parcel.dataAvail() > 0) parcel.readByte() != 0.toByte() else false
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(nama)
        parcel.writeString(golonganDarah)
        parcel.writeString(rhesus)
        parcel.writeString(noHp)
        parcel.writeString(kecamatan)
        parcel.writeLong(tanggalDonorTerakhir)
        parcel.writeString(userId)
        parcel.writeString(fotoUri)
        parcel.writeByte(if (cardEnabled) 1 else 0)
        parcel.writeByte(if (isDemo) 1 else 0)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<Pendonor> {
        override fun createFromParcel(parcel: Parcel): Pendonor {
            return Pendonor(parcel)
        }

        override fun newArray(size: Int): Array<Pendonor?> {
            return arrayOfNulls(size)
        }
    }
}