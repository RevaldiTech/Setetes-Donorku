package com.revaldi.donorku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.ItemPendonorBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PendonorAdapter(
    private val onItemClick: (Pendonor) -> Unit
) : ListAdapter<Pendonor, PendonorAdapter.PendonorViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PendonorViewHolder {
        val binding = ItemPendonorBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PendonorViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PendonorViewHolder, position: Int) {
        val item = getItem(position)
        if (item != null) {
            holder.bind(item)
        }
    }

    inner class PendonorViewHolder(
        private val binding: ItemPendonorBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Pendonor) {
            binding.tvNama.text = item.nama

            val rhesusFormatted = if (item.rhesus == "Positif" || item.rhesus == "+") "+" else if (item.rhesus == "Negatif" || item.rhesus == "-") "-" else item.rhesus
            val golDarahRhesus = "${item.golonganDarah}$rhesusFormatted"
            binding.tvGolDarahHp.text = "$golDarahRhesus  •  ${item.noHp}"

            val kecamatanFormatted = if (item.kecamatan.startsWith("Kec", ignoreCase = true)) item.kecamatan else "Kec. ${item.kecamatan}"
            binding.tvKecamatan.text = kecamatanFormatted

            val dateStr = if (item.tanggalDonorTerakhir > 0L) {
                val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                sdf.format(Date(item.tanggalDonorTerakhir))
            } else {
                "-"
            }
            val demoSuffix = if (item.isDemo) {
                "  •  ${binding.root.context.getString(R.string.pendonor_seed_sample_tag)}"
            } else {
                ""
            }
            binding.tvTanggalTerakhir.text = "Terakhir: $dateStr$demoSuffix"

            binding.root.setOnClickListener {
                onItemClick(item)
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Pendonor>() {
            override fun areItemsTheSame(oldItem: Pendonor, newItem: Pendonor): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Pendonor, newItem: Pendonor): Boolean {
                return oldItem == newItem
            }
        }
    }
}