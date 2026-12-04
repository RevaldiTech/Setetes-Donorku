package com.revaldi.donorku.ui.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.VerifiedUddLocation
import com.revaldi.donorku.databinding.ItemUddLocationBinding

class UddLocationAdapter(
    private val onDirectionsClicked: (VerifiedUddLocation) -> Unit
) : ListAdapter<VerifiedUddLocation, UddLocationAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(private val binding: ItemUddLocationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: VerifiedUddLocation) {
            val context = binding.root.context
            binding.tvUddName.text = item.name
            binding.tvUddAddress.text = item.address
            binding.tvUddHours.text = context.getString(R.string.location_hours, item.operationalHours)
            binding.tvUddPhone.text = context.getString(R.string.location_phone, item.phone)

            binding.btnDirections.setOnClickListener {
                onDirectionsClicked(item)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemUddLocationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<VerifiedUddLocation>() {
        override fun areItemsTheSame(
            oldItem: VerifiedUddLocation,
            newItem: VerifiedUddLocation
        ): Boolean = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: VerifiedUddLocation,
            newItem: VerifiedUddLocation
        ): Boolean = oldItem == newItem
    }
}
