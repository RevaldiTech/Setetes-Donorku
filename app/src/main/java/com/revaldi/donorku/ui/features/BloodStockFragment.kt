package com.revaldi.donorku.ui.features

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentStockBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class BloodStockFragment : Fragment() {
    private var _binding: FragmentStockBinding? = null
    private val binding get() = _binding!!
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private var stockListener: ListenerRegistration? = null
    private var demandListener: ListenerRegistration? = null
    private var donorListener: ListenerRegistration? = null

    private val stockViews: Map<String, android.widget.TextView>
        get() = mapOf(
            "A+" to binding.tvStockAp,
            "A-" to binding.tvStockAm,
            "B+" to binding.tvStockBp,
            "B-" to binding.tvStockBm,
            "AB+" to binding.tvStockAbp,
            "AB-" to binding.tvStockAbm,
            "O+" to binding.tvStockOp,
            "O-" to binding.tvStockOm
        )

    private val defaultBloodStock = linkedMapOf(
        "A+" to 50L,
        "A-" to 12L,
        "B+" to 38L,
        "B-" to 9L,
        "AB+" to 21L,
        "AB-" to 7L,
        "O+" to 64L,
        "O-" to 15L
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStockBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        applyDefaultBloodStock()
        applyDefaultUpdatedBanner()
        binding.tvDemandInfo.setText(R.string.stock_default_demand)
        observeBloodStock()
        observeBloodDemand()
        observeRegisteredDonors()
    }

    private fun applyDefaultBloodStock() {
        defaultBloodStock.forEach { (bloodType, amount) ->
            stockViews[bloodType]?.text = getString(
                R.string.stock_count, amount, getString(R.string.stock_unit)
            )
        }
    }

    private fun applyDefaultUpdatedBanner() {
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            .apply { timeZone = TimeZone.getTimeZone("Asia/Jakarta") }
        binding.tvStockUpdatedAt.text = getString(
            R.string.stock_updated_format,
            formatter.format(Date()),
            getString(R.string.stock_source_unknown)
        )
    }

    private fun observeBloodStock() {
        stockListener = firestore.collection("stok_darah")
            .addSnapshotListener { snapshot, error ->
                if (_binding == null) return@addSnapshotListener
                if (error != null) {
                    applyDefaultBloodStock()
                    applyDefaultUpdatedBanner()
                    return@addSnapshotListener
                }

                applyDefaultBloodStock()
                var latestUpdate: Date? = null
                var latestSource = getString(R.string.stock_source_unknown)

                snapshot?.documents.orEmpty().forEach { document ->
                    val bloodType = normalizeBloodType(
                        document.getString("golonganDarah")
                            ?: document.getString("golongan")
                            ?: document.id
                    )
                    val amount = document.getLong("jumlahKantong")
                        ?: document.getLong("jumlah")
                        ?: document.getDouble("jumlahKantong")?.toLong()
                        ?: document.getDouble("jumlah")?.toLong()
                    if (amount != null && amount >= 0L) {
                        stockViews[bloodType]?.text = getString(
                            R.string.stock_count, amount, getString(R.string.stock_unit)
                        )
                    }

                    val updateDate = document.getTimestamp("updatedAt")?.toDate()
                        ?: document.getTimestamp("waktuPembaruan")?.toDate()
                        ?: document.getLong("updatedAt")?.let(::Date)
                    if (updateDate != null && (latestUpdate == null || updateDate.after(latestUpdate))) {
                        latestUpdate = updateDate
                        latestSource = document.getString("sumber")
                            ?.takeIf(String::isNotBlank)
                            ?: getString(R.string.stock_source_unknown)
                    }
                }

                val date = latestUpdate
                if (date == null) {
                    applyDefaultUpdatedBanner()
                } else {
                    val formatter = SimpleDateFormat("dd MMM yyyy, HH.mm 'WIB'", Locale("id", "ID"))
                        .apply { timeZone = TimeZone.getTimeZone("Asia/Jakarta") }
                    binding.tvStockUpdatedAt.text = getString(
                        R.string.stock_updated_format, formatter.format(date), latestSource
                    )
                }
            }
    }

    private fun observeBloodDemand() {
        demandListener = firestore.collection("kebutuhan_darah")
            .addSnapshotListener { snapshot, error ->
                if (_binding == null) return@addSnapshotListener
                if (error != null) {
                    binding.tvDemandInfo.setText(R.string.stock_default_demand)
                    return@addSnapshotListener
                }

                val entries = snapshot?.documents.orEmpty().mapNotNull { document ->
                    val bloodType = document.getString("golonganDarah")
                        ?: document.getString("golongan")
                        ?: return@mapNotNull null
                    val amount = document.getLong("jumlahKantong")
                        ?: document.getLong("jumlah")
                        ?: document.getDouble("jumlahKantong")?.toLong()
                        ?: document.getDouble("jumlah")?.toLong()
                    val location = document.getString("rumahSakit")
                        ?: document.getString("lokasi")
                        ?: getString(R.string.stock_location_unknown)
                    val status = document.getString("status")
                        ?.takeIf(String::isNotBlank)
                        ?: getString(R.string.stock_status_unknown)
                    if (amount == null || amount < 0L) null else getString(
                        R.string.stock_demand_entry, status, amount, bloodType, location
                    )
                }

                binding.tvDemandInfo.text = if (entries.isNotEmpty()) {
                    entries.joinToString(separator = "\n\n")
                } else {
                    getString(R.string.stock_default_demand)
                }
            }
    }

    private fun observeRegisteredDonors() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId.isNullOrBlank()) {
            binding.tvRegisteredDonorCounts.setText(R.string.registered_donors_login)
            return
        }

        donorListener = firestore.collection("pendonor")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (_binding == null) return@addSnapshotListener
                if (error != null) {
                    binding.tvRegisteredDonorCounts.setText(R.string.registered_donors_unavailable)
                    return@addSnapshotListener
                }

                val counts = linkedMapOf(
                    "A+" to 0, "A-" to 0, "B+" to 0, "B-" to 0,
                    "AB+" to 0, "AB-" to 0, "O+" to 0, "O-" to 0
                )
                snapshot?.documents.orEmpty().forEach { document ->
                    val rawType = document.getString("golonganDarah").orEmpty()
                    val rawRhesus = document.getString("rhesus").orEmpty()
                    val bloodType = resolveDonorBloodType(rawType, rawRhesus)
                    if (bloodType in counts) counts[bloodType] = counts.getValue(bloodType) + 1
                }

                val rows = counts.entries.chunked(4).joinToString("\n") { row ->
                    row.joinToString("   •   ") { (type, count) -> "$type: $count" }
                }
                binding.tvRegisteredDonorCounts.text =
                    if (counts.values.sum() == 0) getString(R.string.registered_donors_empty) else rows
            }
    }

    private fun resolveDonorBloodType(typeValue: String, rhesusValue: String): String {
        val type = normalizeBloodType(typeValue)
        if (type in setOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")) return type
        val rhesus = normalizeBloodType(rhesusValue)
        val suffix = when {
            rhesus.contains("-") || rhesus.contains("NEGATIF") -> "-"
            rhesus.contains("+") || rhesus.contains("POSITIF") -> "+"
            else -> return ""
        }
        return "$type$suffix"
    }

    private fun normalizeBloodType(value: String): String =
        value.trim().uppercase().replace('−', '-').replace(" ", "")

    override fun onDestroyView() {
        stockListener?.remove()
        stockListener = null
        demandListener?.remove()
        demandListener = null
        donorListener?.remove()
        donorListener = null
        _binding = null
        super.onDestroyView()
    }
}
