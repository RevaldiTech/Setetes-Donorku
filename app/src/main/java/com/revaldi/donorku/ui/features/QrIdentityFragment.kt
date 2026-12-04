package com.revaldi.donorku.ui.features

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.graphics.pdf.PdfDocument
import android.print.pdf.PrintedPdfDocument
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import androidx.recyclerview.widget.LinearLayoutManager
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.ui.adapter.DonorDigitalCardAdapter
import com.revaldi.donorku.databinding.FragmentQrIdentityBinding
import com.revaldi.donorku.utils.QrCodeGenerator
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.IdentityCodeViewModel
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.min

class QrIdentityFragment : Fragment() {
    private var _binding: FragmentQrIdentityBinding? = null
    private val binding get() = _binding!!
    private val viewModel: IdentityCodeViewModel by viewModels()
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private var codeBitmap: Bitmap? = null
    private var donorDocumentId: String? = null
    private var isRegistration = false
    private lateinit var cardAdapter: DonorDigitalCardAdapter
    private var donorCardsListener: ListenerRegistration? = null

    private val createDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri -> uri?.let(::saveCode) }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQrIdentityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        isRegistration = findNavController().currentDestination?.id == R.id.navigation_kode_pendaftaran
        binding.tvTitle.setText(if (isRegistration) R.string.feature_code_title else R.string.feature_card_title)
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnSave.setOnClickListener {
            createDocument.launch("SETETES-${if (isRegistration) "Pendaftaran" else "Kartu"}-${System.currentTimeMillis()}.png")
        }
        binding.btnShare.setOnClickListener { shareCode() }
        binding.btnPrint.setOnClickListener { printCard() }
        binding.btnDeleteCard.setOnClickListener { confirmDeleteCard() }
        binding.btnRestoreCard.setOnClickListener { setCardEnabled(true) }

        if (isRegistration) {
            viewModel.identifier.observe(viewLifecycleOwner) { resource ->
                when (resource) {
                    Resource.Loading -> showLoading()
                    is Resource.Success -> resource.data?.takeIf(String::isNotBlank)
                        ?.let(::showRegistrationCode) ?: showEmpty()
                    is Resource.Error -> showError(resource.message)
                }
            }
            viewModel.load(true)
        } else {
            cardAdapter = DonorDigitalCardAdapter(::selectDonorCard, ::confirmDeleteCard)
            binding.rvDonorCards.layoutManager = LinearLayoutManager(requireContext())
            binding.rvDonorCards.adapter = cardAdapter
            loadDonorCards()
        }
    }

    private fun showLoading() {
        binding.progressBar.visibility = View.VISIBLE
        binding.actions.visibility = View.GONE
        binding.cardDonor.visibility = View.GONE
        binding.rvDonorCards.visibility = View.GONE
        binding.ivQrCode.visibility = View.GONE
        binding.tvStatus.setText(R.string.feature_data_loading)
    }

    private fun showEmpty() {
        binding.progressBar.visibility = View.GONE
        binding.actions.visibility = View.GONE
        binding.cardDonor.visibility = View.GONE
        binding.rvDonorCards.visibility = View.GONE
        binding.ivQrCode.visibility = View.GONE
        binding.tvStatus.setText(if (isRegistration) R.string.feature_code_empty else R.string.feature_card_empty)
    }

    private fun showError(message: String) {
        binding.progressBar.visibility = View.GONE
        binding.actions.visibility = View.GONE
        binding.cardDonor.visibility = View.GONE
        binding.rvDonorCards.visibility = View.GONE
        binding.ivQrCode.visibility = View.GONE
        binding.tvStatus.text = message
    }

    private fun showRegistrationCode(identifier: String) {
        val bitmap = QrCodeGenerator.generate("setetes:v1:registration:$identifier")
        replaceCodeBitmap(bitmap)
        binding.progressBar.visibility = View.GONE
        binding.cardDonor.visibility = View.GONE
        binding.rvDonorCards.visibility = View.GONE
        binding.ivQrCode.setImageBitmap(bitmap)
        binding.ivQrCode.visibility = View.VISIBLE
        binding.tvStatus.setText(R.string.feature_code_title)
        binding.tvQrInfo.setText(R.string.feature_qr_description)
        binding.actions.visibility = View.VISIBLE
        binding.cardActions.visibility = View.GONE
        binding.btnRestoreCard.visibility = View.GONE
    }

    private fun loadDonorCards() {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            showError(getString(R.string.schedule_login_required))
            return
        }
        showLoading()
        donorCardsListener?.remove()
        donorCardsListener = firestore.collection("pendonor")
            .whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (_binding == null) return@addSnapshotListener
                if (error != null) {
                    showError(error.localizedMessage ?: getString(R.string.feature_card_empty))
                    return@addSnapshotListener
                }
                val cards = snapshot?.documents.orEmpty().mapNotNull { document ->
                    document.toObject(Pendonor::class.java)?.apply { id = document.id }
                }.sortedBy { it.nama.lowercase(Locale.forLanguageTag("id-ID")) }
                if (cards.isEmpty()) {
                    showEmpty()
                } else {
                    binding.progressBar.visibility = View.GONE
                    binding.cardDonor.visibility = View.GONE
                    binding.ivQrCode.visibility = View.GONE
                    binding.rvDonorCards.visibility = View.VISIBLE
                    binding.tvStatus.text = getString(R.string.donor_card_count, cards.size)
                    binding.tvQrInfo.setText(R.string.donor_card_qr_note)
                    binding.actions.visibility = View.VISIBLE
                    binding.cardActions.visibility = View.VISIBLE
                    cardAdapter.submitList(cards) {
                        val selected = cards.firstOrNull { it.id == cardAdapter.selectedId } ?: cards.first()
                        cardAdapter.select(selected)
                    }
                }
            }
    }

    private fun selectDonorCard(item: Pendonor) {
        donorDocumentId = item.id
        replaceCodeBitmap(QrCodeGenerator.generate("setetes:v1:donor:${item.id}"))
        val enabled = item.cardEnabled
        val statusLabel = getString(
            if (enabled) R.string.donor_card_status_active else R.string.donor_card_status_disabled
        )
        binding.tvStatus.text = getString(
            R.string.donor_card_selected_status,
            cardAdapter.itemCount,
            item.nama,
            statusLabel
        )
        binding.cardActions.visibility = View.VISIBLE
        binding.btnDeleteCard.isEnabled = enabled
        binding.btnRestoreCard.visibility = if (enabled) View.GONE else View.VISIBLE
        binding.btnSave.isEnabled = enabled
        binding.btnShare.isEnabled = enabled
    }

    private fun loadDonorCard(documentId: String) {
        val uid = auth.currentUser?.uid ?: run {
            showError(getString(R.string.schedule_login_required))
            return
        }
        firestore.collection("pendonor").document(documentId).get()
            .addOnSuccessListener { document ->
                if (_binding == null) return@addOnSuccessListener
                if (!document.exists() || document.getString("userId") != uid) {
                    showError(getString(R.string.feature_card_empty))
                    return@addOnSuccessListener
                }
                donorDocumentId = document.id
                val name = document.getString("nama").orEmpty()
                val blood = document.getString("golonganDarah").orEmpty()
                val rhesus = document.getString("rhesus").orEmpty()
                binding.tvDonorName.text = name.ifBlank { getString(R.string.nama_lengkap) }
                binding.tvBloodType.text = getString(R.string.donor_blood_type, blood, rhesus)
                binding.tvDonorNumber.text = getString(R.string.donor_number, document.id.takeLast(8).uppercase())
                val bitmap = QrCodeGenerator.generateBarcode("setetes:v1:donor:$documentId")
                replaceCodeBitmap(bitmap)
                binding.ivBarcode.setImageBitmap(bitmap)
                binding.progressBar.visibility = View.GONE
                binding.ivQrCode.visibility = View.GONE
                binding.tvQrInfo.setText(R.string.donor_card_qr_note)
                val isEnabled = document.getBoolean("cardEnabled") != false
                binding.cardDonor.visibility = if (isEnabled) View.VISIBLE else View.GONE
                binding.tvStatus.setText(if (isEnabled) R.string.feature_card_title else R.string.donor_card_deleted)
                binding.actions.visibility = View.VISIBLE
                binding.cardActions.visibility = if (isEnabled) View.VISIBLE else View.GONE
                binding.btnRestoreCard.visibility = if (isEnabled) View.GONE else View.VISIBLE
                binding.btnSave.isEnabled = isEnabled
                binding.btnShare.isEnabled = isEnabled
            }
            .addOnFailureListener { error ->
                if (_binding != null) showError(error.localizedMessage ?: getString(R.string.feature_card_empty))
            }
    }

    private fun replaceCodeBitmap(bitmap: Bitmap) {
        codeBitmap?.recycle()
        codeBitmap = bitmap
    }

    private fun confirmDeleteCard(item: Pendonor? = null) {
        val selectedItem = item ?: cardAdapter.currentList.firstOrNull { it.id == donorDocumentId } ?: return
        if (item != null) cardAdapter.select(item)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.donor_card_delete)
            .setMessage(R.string.donor_card_delete_confirm)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.hapus) { _, _ -> setCardEnabled(false, selectedItem.id) }
            .show()
    }

    private fun setCardEnabled(enabled: Boolean, targetId: String? = donorDocumentId) {
        val uid = auth.currentUser?.uid
        val documentId = targetId
        if (uid.isNullOrBlank() || documentId.isNullOrBlank()) return
        val ref = firestore.collection("pendonor").document(documentId)
        firestore.runTransaction { transaction ->
            val document = transaction.get(ref)
            if (!document.exists() || document.getString("userId") != uid) {
                throw SecurityException("Kartu bukan milik akun yang sedang login.")
            }
            transaction.update(ref, mapOf(
                "cardEnabled" to enabled,
                "cardUpdatedAt" to Timestamp.now()
            ))
        }.addOnSuccessListener {
            if (_binding != null) {
                val updatedCards = cardAdapter.currentList.map { card ->
                    if (card.id == documentId) card.copy(cardEnabled = enabled) else card
                }
                cardAdapter.submitList(updatedCards) {
                    updatedCards.firstOrNull { it.id == documentId }?.let(cardAdapter::select)
                }
            }
        }.addOnFailureListener { error ->
            if (_binding != null) Toast.makeText(requireContext(), error.localizedMessage ?: getString(R.string.donor_card_update_failed), Toast.LENGTH_LONG).show()
        }
    }

    private fun saveCode(uri: Uri) {
        val bitmap = codeBitmap ?: return
        try {
            val output = requireContext().contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Output stream unavailable")
            output.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw IllegalStateException("PNG encoding failed")
            }
            Toast.makeText(requireContext(), R.string.feature_qr_saved, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.feature_qr_save_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun shareCode() {
        val bitmap = codeBitmap ?: return
        try {
            val file = File(requireContext().cacheDir, "setetes-code.png")
            file.outputStream().use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw IllegalStateException("PNG encoding failed")
            }
            val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newUri(requireContext().contentResolver, "SETETES", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.feature_qr_share)))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), R.string.feature_qr_share_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun printCard() {
        val card = cardAdapter.selectedCardView(binding.rvDonorCards)
        if (card == null || card.width <= 0 || card.height <= 0) {
            Toast.makeText(requireContext(), R.string.donor_card_print_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val bitmap = Bitmap.createBitmap(card.width, card.height, Bitmap.Config.ARGB_8888)
        card.draw(android.graphics.Canvas(bitmap))
        val printManager = requireContext().getSystemService(android.content.Context.PRINT_SERVICE) as PrintManager
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setResolution(PrintAttributes.Resolution("setetes", "SETETES", 300, 300))
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print("Kartu Donor SETETES", object : PrintDocumentAdapter() {
            override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes, cancellationSignal: android.os.CancellationSignal, callback: LayoutResultCallback, extras: Bundle?) {
                if (cancellationSignal.isCanceled) callback.onLayoutCancelled()
                else callback.onLayoutFinished(
                    PrintDocumentInfo.Builder("kartu-donor-setetes.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build(),
                    true
                )
            }

            override fun onWrite(pages: Array<out PageRange>, destination: android.os.ParcelFileDescriptor, cancellationSignal: android.os.CancellationSignal, callback: WriteResultCallback) {
                val pdf = PrintedPdfDocument(requireContext(), attributes)
                try {
                    val page = pdf.startPage(0)
                    val area = page.info.contentRect
                    val scale = min(area.width().toFloat() / bitmap.width, area.height().toFloat() / bitmap.height)
                    val width = bitmap.width * scale
                    val height = bitmap.height * scale
                    val left = area.left + (area.width() - width) / 2f
                    val top = area.top + (area.height() - height) / 2f
                    page.canvas.drawBitmap(bitmap, null, RectF(left, top, left + width, top + height), Paint(Paint.ANTI_ALIAS_FLAG))
                    pdf.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use(pdf::writeTo)
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (error: Exception) {
                    callback.onWriteFailed(error.localizedMessage)
                } finally {
                    pdf.close()
                    bitmap.recycle()
                }
            }
        }, attributes)
    }

    override fun onDestroyView() {
        binding.ivQrCode.setImageDrawable(null)
        binding.ivBarcode.setImageDrawable(null)
        donorCardsListener?.remove()
        donorCardsListener = null
        if (::cardAdapter.isInitialized) {
            cardAdapter.clearCache()
        }
        binding.rvDonorCards.adapter = null
        codeBitmap?.recycle()
        codeBitmap = null
        _binding = null
        super.onDestroyView()
    }
}
