package com.darhub.krishikart.ui.view

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentInvoiceBinding
import com.darhub.krishikart.ui.util.DateUtils
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class InvoiceFragment : Fragment() {

    private var _binding: FragmentInvoiceBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentInvoiceBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupClickListeners()
        observeOrderDetails()
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnShare.setOnClickListener {
            shareInvoice()
        }

        binding.btnDownloadPdf.setOnClickListener {
            downloadInvoice()
        }

        binding.btnPrint.setOnClickListener {
            printInvoice()
        }
    }

    private fun observeOrderDetails() {
        // Default User Information setup
        val sessionManager = SessionManager(requireContext())
        val userDetails = sessionManager.getUserDetails()
        val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary } ?: appViewModel.userAddresses.value?.firstOrNull()
        
        val fallbackAddr = userDetails.location.ifBlank { "Delivery Address Not Set" }
        val fullAddr = savedAddr?.let {
            listOfNotNull(it.fullAddress.ifBlank { null }, it.village.ifBlank { null }, it.district.ifBlank { null }, it.state.ifBlank { null }, it.pincode.ifBlank { null }).joinToString(", ")
        } ?: fallbackAddr

        val formattedName = userDetails.name.ifBlank { "Customer Name" }
        val formattedAddress = "$fullAddr\n+91 ${userDetails.phone}\n${userDetails.email}"
        
        binding.tvBillToName.text = formattedName
        binding.tvBillToAddress.text = formattedAddress
        binding.tvShipToName.text = formattedName
        binding.tvShipToAddress.text = formattedAddress

        // Observe selected order first
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { selectedOrder ->
            if (selectedOrder != null) {
                bindOrderMetadata(selectedOrder)
                if (selectedOrder.items.isNotEmpty()) {
                    populateItemsTable(selectedOrder.items)
                    updateSummary(selectedOrder.items)
                }
            }
        }

        // Order history meta-data binding fallback
        viewModel.orderHistory.observe(viewLifecycleOwner) { history ->
            if (viewModel.selectedOrderForPayment.value == null) {
                val latestOrder = history.firstOrNull()
                if (latestOrder != null) {
                    bindOrderMetadata(latestOrder)
                } else {
                    val currentDate = DateUtils.getCurrentDateOnly()
                    val currentTime = DateUtils.getCurrentTimeOnly()
                    binding.tvInvoiceDate.text = ": $currentDate"
                    binding.tvInvoiceOrderDateTime.text = ": $currentDate $currentTime"
                }
            }
        }

        viewModel.lastOrderItems.observe(viewLifecycleOwner) { items ->
            if (viewModel.selectedOrderForPayment.value == null && items != null) {
                populateItemsTable(items)
                updateSummary(items)
            }
        }
    }

    private fun bindOrderMetadata(order: Order) {
        binding.tvInvoiceNumber.text = "# INV-${order.id}"
        binding.tvInvoiceOrderId.text = ": ${order.id}"
        binding.tvInvoiceDate.text = ": ${order.date}"
        binding.tvInvoiceOrderDateTime.text = ": ${order.date} ${order.time}"
        binding.tvInvoicePaymentMethod.text = ": ${if (order.paymentMethod.isNotBlank()) order.paymentMethod else "UPI"}"
        binding.tvInvoicePaymentStatus.text = ": ${if (order.paymentStatus.isNotBlank()) order.paymentStatus else "Paid"}"

        val sessionManager = SessionManager(requireContext())
        val userDetails = sessionManager.getUserDetails()
        val formattedName = order.customerName?.ifBlank { null } ?: userDetails.name.ifBlank { "Customer Name" }
        val phone = order.customerPhone?.ifBlank { null } ?: userDetails.phone
        val formattedPhone = if (phone.startsWith("+91")) phone else "+91 $phone"

        if (order.deliveryInfo.isNotBlank() && order.deliveryInfo != "Delivery in progress") {
            val cleanAddr = order.deliveryInfo.removePrefix("Delivery to: ")
            val formattedAddress = "$cleanAddr\n$formattedPhone\n${userDetails.email}"
            binding.tvBillToName.text = formattedName
            binding.tvBillToAddress.text = formattedAddress
            binding.tvShipToName.text = formattedName
            binding.tvShipToAddress.text = formattedAddress
        }
    }

    private fun updateSummary(items: List<CartItem>) {
        var totalOldPrice = 0
        var totalCurrentPrice = 0
        var totalCount = 0
        
        items.forEach { 
            totalOldPrice += it.oldPrice * it.quantity
            totalCurrentPrice += it.price * it.quantity
            totalCount += it.quantity
        }
        
        val discount = totalOldPrice - totalCurrentPrice
        val deliveryCharge = if (totalCurrentPrice >= 500) 0 else 60
        val finalTotal = totalCurrentPrice + deliveryCharge
        
        binding.tvItemsTotalLabel.text = "Items Total ($totalCount Items)"
        binding.tvItemsTotalValue.text = "₹$totalOldPrice"
        binding.tvDiscountValueInvoice.text = "- ₹$discount"
        
        if (deliveryCharge == 0) {
            val deliverySpan = SpannableString("₹60 FREE")
            deliverySpan.setSpan(StrikethroughSpan(), 0, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            deliverySpan.setSpan(ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_gray)), 0, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            deliverySpan.setSpan(ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.text_green)), 4, 8, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            binding.tvDeliveryChargesInvoice.text = deliverySpan
        } else {
            binding.tvDeliveryChargesInvoice.text = "₹60"
            binding.tvDeliveryChargesInvoice.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
        }

        binding.tvTotalAmountInvoice.text = "₹$finalTotal"
        binding.tvGrandTotalInvoice.text = "₹$finalTotal"
        
        val taxable = (finalTotal * 0.9).toInt()
        binding.tvTaxableValue.text = "₹$taxable.00"
        binding.tvAmountInWords.text = "One Thousand Two Hundred Fifty Six Rupees Only"
    }

    private fun populateItemsTable(items: List<CartItem>) {
        // Keep the first row (the header) and remove the rest
        if (binding.tlItems.childCount > 1) {
            binding.tlItems.removeViews(1, binding.tlItems.childCount - 1)
        }
        
        items.forEachIndexed { index, item ->
            val row = TableRow(requireContext())
            row.setPadding(0, 8, 0, 8)
            
            row.addView(createCell((index + 1).toString(), true))
            
            val detailsLayout = LayoutInflater.from(requireContext()).inflate(R.layout.cell_invoice_details, row, false)
            detailsLayout.findViewById<TextView>(R.id.tvCellName).text = item.name
            detailsLayout.findViewById<TextView>(R.id.tvCellSize).text = "Size: ${item.size}"
            
            val ivCellImage = detailsLayout.findViewById<ImageView>(R.id.ivCellImage)
            ProductImageMapper.loadProductImage(
                imageView = ivCellImage,
                imageUrl = item.imageUrl,
                imageResId = item.imageResId,
                productName = item.name
            )

            row.addView(detailsLayout)
            
            row.addView(createCell("3808", true))
            row.addView(createCell(item.quantity.toString(), true))
            row.addView(createCell("₹${item.price}", true))
            row.addView(createCell("10%\n(-₹${(item.price * 0.1).toInt()})", true))
            row.addView(createCell("₹${(item.price * 0.9).toInt()}", true))
            row.addView(createCell("₹0", true))
            row.addView(createCell("₹${item.price * item.quantity}", true))

            binding.tlItems.addView(row)
            
            val divider = View(requireContext())
            val params = TableLayout.LayoutParams(TableLayout.LayoutParams.MATCH_PARENT, 1)
            divider.layoutParams = params
            divider.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.divider_gray))
            binding.tlItems.addView(divider)
        }
    }

    private fun createCell(text: String, center: Boolean = false): TextView {
        val tv = TextView(requireContext())
        tv.text = text
        tv.textSize = 9f
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
        if (center) tv.gravity = Gravity.CENTER
        tv.setPadding(4, 0, 4, 0)
        return tv
    }

    // --- WORKING FUNCTIONALITY ---

    private fun shareInvoice() {
        val bitmap = createBitmapFromView(binding.invoiceContent) ?: return
        val uri = saveBitmapToCache(bitmap) ?: return

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share Invoice"))
    }

    private fun downloadInvoice() {
        val bitmap = createBitmapFromView(binding.invoiceContent) ?: return
        val fileName = "Invoice_${System.currentTimeMillis()}.png"
        
        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveBitmapToPublicStorage(bitmap, fileName)
        } else {
            saveBitmapToPublicStorage(bitmap, fileName) 
        }

        if (saved) {
            Toast.makeText(requireContext(), "Invoice downloaded to Gallery", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(requireContext(), "Failed to download invoice", Toast.LENGTH_SHORT).show()
        }
    }

    private fun printInvoice() {
        val printManager = requireActivity().getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "${getString(R.string.app_name)} Invoice"
        
        val bitmap = createBitmapFromView(binding.invoiceContent) ?: return
        
        val printAdapter = object : PrintDocumentAdapter() {
            override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback?, extras: Bundle?) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(jobName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor?, cancellationSignal: CancellationSignal?, callback: WriteResultCallback?) {
                val pdfDocument = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
                val page = pdfDocument.startPage(pageInfo)
                
                val canvas = page.canvas
                canvas.drawBitmap(bitmap, 0f, 0f, null)
                pdfDocument.finishPage(page)

                try {
                    pdfDocument.writeTo(FileOutputStream(destination?.fileDescriptor))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.toString())
                } finally {
                    pdfDocument.close()
                }
                callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            }
        }
        
        printManager.print(jobName, printAdapter, null)
    }

    // --- HELPER METHODS ---

    private fun createBitmapFromView(view: View): Bitmap? {
        val totalHeight = (view as ViewGroup).getChildAt(0).height
        val totalWidth = view.width
        
        if (totalHeight <= 0 || totalWidth <= 0) return null

        val bitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgDrawable = view.background
        if (bgDrawable != null) bgDrawable.draw(canvas) else canvas.drawColor(Color.WHITE)
        view.draw(canvas)
        return bitmap
    }

    private fun saveBitmapToCache(bitmap: Bitmap): Uri? {
        val cachePath = File(requireContext().cacheDir, "images")
        cachePath.mkdirs()
        val file = File(cachePath, "invoice_share.png")
        val stream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        stream.close()
        return FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
    }

    private fun saveBitmapToPublicStorage(bitmap: Bitmap, fileName: String): Boolean {
        val contentResolver = requireContext().contentResolver
        val imageUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KrishiKart")
            }
            contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        } else {
            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString()
            val file = File(imagesDir, fileName)
            Uri.fromFile(file)
        }

        return try {
            imageUri?.let { uri ->
                val outputStream: OutputStream? = contentResolver.openOutputStream(uri)
                outputStream?.let {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    it.close()
                    true
                } ?: false
            } ?: false
        } catch (e: Exception) {
            false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}