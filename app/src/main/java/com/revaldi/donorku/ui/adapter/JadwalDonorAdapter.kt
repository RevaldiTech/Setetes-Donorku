package com.revaldi.donorku.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import com.revaldi.donorku.data.model.JadwalDonor
import com.revaldi.donorku.databinding.ItemJadwalDonorBinding
import com.revaldi.donorku.utils.UiMotion

class JadwalDonorAdapter(
    private val onEdit: (JadwalDonor) -> Unit,
    private val onRegister: (JadwalDonor) -> Unit,
    private val onDelete: (JadwalDonor) -> Unit
) : ListAdapter<JadwalDonor, JadwalDonorAdapter.ViewHolder>(DIFF_CALLBACK) {
    private val animatedIds = mutableSetOf<String>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemJadwalDonorBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    inner class ViewHolder(private val binding: ItemJadwalDonorBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(item: JadwalDonor, position: Int) {
            binding.tvDate.text = JadwalDonor.date(item.mulai)
            binding.tvTime.text = "${JadwalDonor.time(item.mulai)} – ${JadwalDonor.time(item.selesai)}"
            binding.tvOrganizer.text = item.penyelenggara
            binding.tvLocation.text = "${item.lokasi}\n${item.alamat}"
            binding.tvSource.text = if (item.personal) {
                binding.root.context.getString(com.revaldi.donorku.R.string.schedule_personal_source, item.sumber)
            } else item.sumber

            binding.btnEdit.visibility = if (item.personal) View.VISIBLE else View.GONE
            binding.btnDelete.visibility = if (item.personal) View.VISIBLE else View.GONE
            binding.btnEdit.setOnClickListener { onEdit(item) }
            binding.btnDelete.setOnClickListener { onDelete(item) }
            binding.btnRegister.setOnClickListener { onRegister(item) }
            UiMotion.installPressScale(binding.btnEdit)
            UiMotion.installPressScale(binding.btnDelete)
            UiMotion.installPressScale(binding.btnRegister)

            val stableItemKey = "${item.personal}:${item.id}"
            if (animatedIds.add(stableItemKey)) {
                UiMotion.animateListEntry(binding.root, position)
            }
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<JadwalDonor>() {
            override fun areItemsTheSame(oldItem: JadwalDonor, newItem: JadwalDonor): Boolean =
                oldItem.id == newItem.id && oldItem.personal == newItem.personal

            override fun areContentsTheSame(oldItem: JadwalDonor, newItem: JadwalDonor): Boolean =
                oldItem == newItem
        }
    }
}
