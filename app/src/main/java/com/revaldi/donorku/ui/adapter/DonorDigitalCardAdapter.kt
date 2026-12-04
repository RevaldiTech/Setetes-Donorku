package com.revaldi.donorku.ui.adapter

import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.ItemDonorDigitalCardBinding
import com.revaldi.donorku.utils.QrCodeGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DonorDigitalCardAdapter(
    private val onCardSelected: (Pendonor) -> Unit,
    private val onDeleteCard: (Pendonor) -> Unit
) : ListAdapter<Pendonor, DonorDigitalCardAdapter.CardViewHolder>(DIFF) {

    var selectedId: String? = null
        private set

    private val qrCache = mutableMapOf<String, Bitmap>()

    fun clearCache() {
        qrCache.clear()
    }

    fun select(item: Pendonor) {
        val previousId = selectedId
        selectedId = item.id
        onCardSelected(item)
        currentList.indexOfFirst { it.id == previousId }.takeIf { it >= 0 }?.let(::notifyItemChanged)
        currentList.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 }?.let(::notifyItemChanged)
    }

    fun selectedCardView(recyclerView: RecyclerView): android.view.View? {
        val id = selectedId ?: return null
        return (0 until recyclerView.childCount)
            .map(recyclerView::getChildAt)
            .firstOrNull { it.tag == id }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val binding = ItemDonorDigitalCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return CardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CardViewHolder(
        private val binding: ItemDonorDigitalCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: Pendonor) {
            val context = binding.root.context
            binding.root.tag = item.id
            binding.tvDonorName.text = item.nama
            val rhesus = when (item.rhesus.trim().lowercase()) {
                "+", "positif", "positif (+)" -> "+"
                "-", "negatif", "negatif (-)" -> "-"
                else -> item.rhesus
            }
            binding.tvBloodType.text = context.getString(
                R.string.donor_blood_type, item.golonganDarah, rhesus
            )
            binding.tvDonorNumber.text = context.getString(
                R.string.donor_number, item.id.takeLast(8).uppercase()
            )
            binding.tvLocation.text = if (item.kecamatan.isBlank()) {
                "-"
            } else if (item.kecamatan.startsWith("Kec", ignoreCase = true)) {
                item.kecamatan
            } else {
                "Kec. ${item.kecamatan}"
            }
            binding.tvLastDonation.text = if (item.tanggalDonorTerakhir > 0L) {
                val formatter = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Jakarta")
                }
                val date = formatter.format(Date(item.tanggalDonorTerakhir))
                context.getString(R.string.donor_last_donation, date)
            } else {
                context.getString(R.string.donor_last_donation_unknown)
            }
            val qrBitmap = qrCache.getOrPut(item.id) {
                QrCodeGenerator.generate("setetes:v1:donor:${item.id}", 320)
            }
            binding.ivDonorQr.setImageBitmap(qrBitmap)
            val enabled = item.cardEnabled
            binding.tvCardStatus.text = context.getString(
                when {
                    item.isDemo && enabled -> R.string.donor_card_demo_active
                    item.isDemo && !enabled -> R.string.donor_card_demo_disabled
                    enabled -> R.string.donor_card_status_active
                    else -> R.string.donor_card_status_disabled
                }
            )
            binding.cardRoot.strokeWidth = if (item.id == selectedId) 3 else 1
            binding.cardRoot.setOnClickListener { select(item) }
            binding.btnDeleteCard.visibility = if (enabled) android.view.View.VISIBLE else android.view.View.GONE
            binding.btnDeleteCard.setOnClickListener { onDeleteCard(item) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Pendonor>() {
            override fun areItemsTheSame(oldItem: Pendonor, newItem: Pendonor) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Pendonor, newItem: Pendonor) = oldItem == newItem
        }
    }
}