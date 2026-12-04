package com.revaldi.donorku.ui.adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.ItemRiwayatBinding
import com.revaldi.donorku.utils.UiMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RiwayatAdapter(
    private val onDeleteClick: ((Pendonor) -> Unit)? = null
) : ListAdapter<Pendonor, RiwayatAdapter.RiwayatViewHolder>(DIFF_CALLBACK) {
    private val animatedIds = mutableSetOf<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RiwayatViewHolder {
        val binding = ItemRiwayatBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RiwayatViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RiwayatViewHolder, position: Int) {
        val item = getItem(position)
        if (item != null) {
            holder.bind(item)
        }
    }

    inner class RiwayatViewHolder(
        private val binding: ItemRiwayatBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Pendonor) {
            binding.tvNamaRiwayat.text = item.nama
            bindPhoto(item.fotoUri)
            if (animatedIds.add(item.id)) {
                UiMotion.animateListEntry(binding.root, bindingAdapterPosition.coerceAtLeast(0))
            }

            val rhesus = when {
                item.rhesus == "+" || item.rhesus.contains("Positif") -> "+"
                item.rhesus == "-" || item.rhesus.contains("Negatif") -> "-"
                else -> item.rhesus
            }
            binding.tvGolDarahRiwayat.text = "${item.golonganDarah}$rhesus"

            val dateStr = if (item.tanggalDonorTerakhir > 0L) {
                val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                sdf.format(Date(item.tanggalDonorTerakhir))
            } else {
                "-"
            }
            binding.tvTanggalRiwayat.text = dateStr
            binding.btnDeleteRiwayat.visibility = if (onDeleteClick == null) android.view.View.GONE else android.view.View.VISIBLE
            binding.btnDeleteRiwayat.setOnClickListener { onDeleteClick?.invoke(item) }
            UiMotion.installPressScale(binding.btnDeleteRiwayat)
        }

        private fun bindPhoto(photoUri: String?) {
            val image = binding.ivFotoPendonorRiwayat
            image.setImageResource(com.revaldi.donorku.R.drawable.ic_blood_drop)
            image.setPadding(12, 12, 12, 12)
            image.imageTintList = ContextCompat.getColorStateList(
                binding.root.context,
                com.revaldi.donorku.R.color.primary_red
            )

            val uri = photoUri?.takeIf { it.isNotBlank() }?.let {
                runCatching { Uri.parse(it) }.getOrNull()
            } ?: return

            runCatching {
                image.setImageURI(uri)
                if (image.drawable != null) {
                    image.setPadding(0, 0, 0, 0)
                    image.imageTintList = null
                } else {
                    image.setImageResource(com.revaldi.donorku.R.drawable.ic_blood_drop)
                }
            }.onFailure {
                image.setImageResource(com.revaldi.donorku.R.drawable.ic_blood_drop)
                image.setPadding(12, 12, 12, 12)
                image.imageTintList = ContextCompat.getColorStateList(
                    binding.root.context,
                    com.revaldi.donorku.R.color.primary_red
                )
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Pendonor>() {
            override fun areItemsTheSame(oldItem: Pendonor, newItem: Pendonor): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Pendonor, newItem: Pendonor): Boolean =
                oldItem == newItem
        }
    }
}
