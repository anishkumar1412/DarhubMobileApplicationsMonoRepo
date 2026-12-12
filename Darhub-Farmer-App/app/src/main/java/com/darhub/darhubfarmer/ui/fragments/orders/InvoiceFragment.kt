package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.print.PrintHelper
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.utils.BookingUi
import kotlinx.coroutines.launch
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import java.io.File
import java.io.FileOutputStream

class InvoiceFragment : Fragment(R.layout.fragment_invoice) {

    private lateinit var appViewModel: AppViewModel
    private var currentBookingId: String = "BK2505222001"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        currentBookingId = arguments?.getString("BOOKING_ID") ?: arguments?.getString("TRANSACTION_ID") ?: "BK2505222001"

        setupClickListeners(view)
        populateInvoiceData(view)
        // A real booking replaces the sample figures with what the API reports
        BookingDetailStore.get(currentBookingId)?.let { bindRealInvoice(view, it) }
        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(currentBookingId)?.let { bindRealInvoice(view, it) }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun bindRealInvoice(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        val pay = d.payment
        val total = pay?.totalPayable ?: 0.0
        val days = d.numOfDays ?: 1
        val date = BookingUi.dateRange(d.startDate, d.endDate, days) ?: dash(d.scheduledDate)
        val area = BookingUi.acres(d.farm?.totalAcres)

        tv(R.id.tvInvNoRow).text = getString(R.string.colon_format, "Invoice No.", dash(pay?.invoiceNo))
        tv(R.id.tvInvDateRow).text = getString(R.string.colon_format, "Invoice Date", dash(pay?.invoiceDate))
        tv(R.id.tvPayDateRow).text = getString(R.string.colon_format, "Payment Date", dash(pay?.paymentDate))
        tv(R.id.tvPayStatusRow).text = getString(R.string.colon_format, "Payment Status", dash(pay?.statusLabel))

        tv(R.id.tvInvClientName).text = dash(d.farmer?.name)
        tv(R.id.tvInvClientPhone).text = dash(d.farmer?.phone)
        tv(R.id.tvInvClientAddress).text = dash(d.farmer?.billingAddress ?: d.location)

        tv(R.id.tvInvDetBookingId).text = getString(R.string.colon_format, "Booking ID", BookingUi.shortId(d.bookingId))
        tv(R.id.tvInvDetServiceDate).text = getString(R.string.colon_format, "Service Date & Time", "$date, ${dash(d.scheduledTimeWindow)}")
        tv(R.id.tvInvDetField).text = getString(R.string.colon_format, "Field", dash(d.farm?.fieldName))
        tv(R.id.tvInvDetArea).text = getString(R.string.colon_format, "Area", area)
        tv(R.id.tvInvDetPilot).text = getString(R.string.colon_format, "Pilot", dash(d.pilot?.name))
        tv(R.id.tvInvDetDuration).text = getString(R.string.colon_format, "Duration", BookingUi.daysLabel(days))

        tv(R.id.tvTableServiceTitle).text = BookingUi.cropTitle(d)
        tv(R.id.tvTableServiceSub).text = dash(d.service?.subCategory)
        tv(R.id.tvTableSpraySol).text = "Spray Solution: ${dash(d.service?.spraySolution)}"
        tv(R.id.tvTableAppRate).text = "Application Rate: ${dash(d.service?.applicationRate)}"
        tv(R.id.tvTableArea).text = area
        tv(R.id.tvTableRate).text = BookingUi.rupees(d.service?.ratePerAcre)
        tv(R.id.tvTableAmount).text = BookingUi.rupees(pay?.baseAmount)

        tv(R.id.tvInvServiceAmount).text = BookingUi.rupees(pay?.baseAmount)
        val discount = pay?.discountAmount ?: 0.0
        view.findViewById<View>(R.id.rowInvDiscount).visibility = if (discount > 0) View.VISIBLE else View.GONE
        if (discount > 0) tv(R.id.tvInvDiscountAmount).text = "-" + BookingUi.rupees(discount)
        tv(R.id.tvInvTotalPaid).text = BookingUi.rupees(total)

        val online = pay?.onlineAmountPaid ?: 0.0
        val cash = pay?.cashAmountPaid ?: 0.0
        view.findViewById<View>(R.id.rowBreakupOnline).visibility = if (online > 0) View.VISIBLE else View.GONE
        if (online > 0) {
            tv(R.id.tvBreakupOnlineAmt).text = BookingUi.rupees(online)
            tv(R.id.tvBreakupOnlineTxn).text = getString(R.string.label_txn_id_breakup, dash(pay?.onlineTxnId))
        }
        val cashVisibility = if (cash > 0) View.VISIBLE else View.GONE
        view.findViewById<View>(R.id.rowBreakupCash).visibility = cashVisibility
        view.findViewById<View>(R.id.rowBreakupPilotInfo).visibility = cashVisibility
        view.findViewById<View>(R.id.divBreakup).visibility = if (cash > 0 && online > 0) View.VISIBLE else View.GONE
        if (cash > 0) {
            tv(R.id.tvBreakupCashAmt).text = BookingUi.rupees(cash)
            tv(R.id.tvBreakupCashCode).text = getString(R.string.label_confirm_code_breakup, dash(pay?.cashConfirmationCode))
            tv(R.id.tvPilotInfoTop).text = getString(R.string.info_cash_confirmed_by_pilot, BookingUi.rupees(cash))
            tv(R.id.tvPilotInfoBottom).text = "Pilot Name: ${dash(d.pilot?.name)}   |   Contact: ${dash(d.pilot?.phoneNumber)}"
        }

        tv(R.id.tvFooterPhone).text = dash(d.company?.supportPhone)
        tv(R.id.tvFooterEmail).text = dash(d.company?.supportEmail)
        tv(R.id.tvQRBookingId).text = getString(R.string.label_booking_id_qr, BookingUi.shortId(d.bookingId))
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnShare).setOnClickListener { shareInvoice() }
        view.findViewById<View>(R.id.btnBottomDownload).setOnClickListener { downloadInvoicePdf(true) }
        view.findViewById<View>(R.id.btnBottomPrint).setOnClickListener { printInvoice() }
    }

    @SuppressLint("SetTextI18n")
    private fun populateInvoiceData(view: View) {
        val transaction = MainRepository.getTransactionById(currentBookingId)

        // FIXED: Central Brain Mapping with strict mock fallbacks for perfect UI preview
        // If the ViewModel has reset to 0, it forces the mock data so the UI doesn't collapse.
        val baseAmt = appViewModel.pendingBaseAmount.value?.takeIf { it > 0 } ?: 2800
        val totalAmt = appViewModel.pendingTotalPayable.value?.takeIf { it > 0 } ?: 2800
        val onlineAmt = appViewModel.customOnlineAmount.value?.takeIf { it > 0 } ?: 1600
        val cashAmt = appViewModel.calculatedCashAmount.value?.takeIf { it > 0 } ?: 1200
        val discountAmt = appViewModel.pendingDiscountAmount.value ?: 0

        val displayDate = transaction?.date ?: "22 May 2026, 08:30 AM"
        val splitDateOnly = displayDate.split(",").firstOrNull() ?: "22 May 2026"

        // === HEADER DATA ===
        view.findViewById<TextView>(R.id.tvInvNoRow).text = getString(R.string.colon_format, "Invoice No.", "INV2505222001045")
        view.findViewById<TextView>(R.id.tvInvDateRow).text = getString(R.string.colon_format, "Invoice Date", splitDateOnly)
        view.findViewById<TextView>(R.id.tvPayDateRow).text = getString(R.string.colon_format, "Payment Date", splitDateOnly)
        view.findViewById<TextView>(R.id.tvPayStatusRow).text = getString(R.string.colon_format, "Payment Status", getString(R.string.status_paid_in_full))

        // === SECTION 1: BILL TO & DETAILS ===
        view.findViewById<TextView>(R.id.tvInvClientName).text = getString(R.string.mock_customer_name)
        view.findViewById<TextView>(R.id.tvInvClientPhone).text = getString(R.string.mock_customer_phone)
        view.findViewById<TextView>(R.id.tvInvClientAddress).text = getString(R.string.mock_customer_loc)

        view.findViewById<TextView>(R.id.tvInvDetBookingId).text = getString(R.string.colon_format, "Booking ID", BookingUi.shortId(currentBookingId))
        view.findViewById<TextView>(R.id.tvInvDetServiceDate).text = getString(R.string.colon_format, "Service Date & Time", displayDate)
        view.findViewById<TextView>(R.id.tvInvDetField).text = getString(R.string.colon_format, "Field", "Field A")
        view.findViewById<TextView>(R.id.tvInvDetArea).text = getString(R.string.colon_format, "Area", "12.5 Acres")
        view.findViewById<TextView>(R.id.tvInvDetPilot).text = getString(R.string.colon_format, "Pilot", getString(R.string.mock_pilot_name))
        view.findViewById<TextView>(R.id.tvInvDetDuration).text = getString(R.string.colon_format, "Duration", "25 Minutes")

        // === SECTION 2: SERVICE DETAILS TABLE ===
        view.findViewById<TextView>(R.id.tvTableServiceTitle).text = transaction?.title ?: "Rice Spraying Service"
        view.findViewById<TextView>(R.id.tvTableServiceSub).text = "Aero Mark - Rice Spraying"
        view.findViewById<TextView>(R.id.tvTableSpraySol).text = "Spray Solution: Recommended Mix"
        view.findViewById<TextView>(R.id.tvTableAppRate).text = "Application Rate: 0.8 L/acre"

        view.findViewById<TextView>(R.id.tvTableArea).text = "12.5 Acres"
        view.findViewById<TextView>(R.id.tvTableRate).text = "₹224.00"
        view.findViewById<TextView>(R.id.tvTableAmount).text = getString(R.string.dynamic_rupee_format, baseAmt)

        // FIXED: Bind the missing thumbnail image to the table
        view.findViewById<ImageView>(R.id.ivTableThumb).setImageResource(R.drawable.img_drone_field_banner)

        // === SECTION 3: TOTALS ===
        view.findViewById<TextView>(R.id.tvInvServiceAmount).text = getString(R.string.dynamic_rupee_format, baseAmt)

        val rowInvDiscount = view.findViewById<View>(R.id.rowInvDiscount)
        if (discountAmt > 0) {
            rowInvDiscount.visibility = View.VISIBLE
            view.findViewById<TextView>(R.id.tvInvDiscountAmount).text = getString(R.string.dynamic_discount_format, discountAmt)
        } else {
            rowInvDiscount.visibility = View.GONE
        }

        view.findViewById<TextView>(R.id.tvInvTotalPaid).text = getString(R.string.dynamic_rupee_format, totalAmt)

        // === SECTION 4: PAYMENT BREAKUP ===
        val rowOnline = view.findViewById<View>(R.id.rowBreakupOnline)
        if (onlineAmt > 0) {
            rowOnline.visibility = View.VISIBLE
            view.findViewById<TextView>(R.id.tvBreakupOnlineAmt).text = getString(R.string.dynamic_rupee_format, onlineAmt)
            view.findViewById<TextView>(R.id.tvBreakupOnlineTxn).text = getString(R.string.label_txn_id_breakup, "TXN2505222001045")
        } else {
            rowOnline.visibility = View.GONE
        }

        val rowCash = view.findViewById<View>(R.id.rowBreakupCash)
        val rowPilotInfo = view.findViewById<View>(R.id.rowBreakupPilotInfo)
        val divBreakup = view.findViewById<View>(R.id.divBreakup)

        if (cashAmt > 0) {
            rowCash.visibility = View.VISIBLE
            rowPilotInfo.visibility = View.VISIBLE
            divBreakup.visibility = if (onlineAmt > 0) View.VISIBLE else View.GONE

            view.findViewById<TextView>(R.id.tvBreakupCashAmt).text = getString(R.string.dynamic_rupee_format, cashAmt)
            view.findViewById<TextView>(R.id.tvBreakupCashCode).text = getString(R.string.label_confirm_code_breakup, "482751")

            view.findViewById<TextView>(R.id.tvPilotInfoTop).text = getString(R.string.info_cash_confirmed_by_pilot, getString(R.string.dynamic_rupee_format, cashAmt))
            view.findViewById<TextView>(R.id.tvPilotInfoBottom).text = "Pilot Name: Ramesh Kumar   |   Contact: +91 98765 43210   |   Confirmed At: 22 May 2026, 09:25 AM"
        } else {
            rowCash.visibility = View.GONE
            rowPilotInfo.visibility = View.GONE
            divBreakup.visibility = View.GONE
        }

        // === SECTION 5: FOOTER ===
        view.findViewById<TextView>(R.id.tvFooterPhone).text = "+91 98765 43210"
        view.findViewById<TextView>(R.id.tvFooterEmail).text = "support@aeromark.in"
        view.findViewById<TextView>(R.id.tvThankYouDesc).text = getString(R.string.desc_thank_you_invoice, getString(R.string.company_name))
        view.findViewById<TextView>(R.id.tvQRBookingId).text = getString(R.string.label_booking_id_qr, BookingUi.shortId(currentBookingId))
    }

    // --- PDF Export Logic ---
    private fun printInvoice() {
        val bitmap = getFullInvoiceBitmap() ?: return
        val printHelper = PrintHelper(requireContext()).apply { scaleMode = PrintHelper.SCALE_MODE_FIT }
        printHelper.printBitmap("Invoice_${BookingUi.shortId(currentBookingId).removePrefix("#")}", bitmap)
    }

    private fun shareInvoice() {
        val pdfUri = downloadInvoicePdf(false)
        if (pdfUri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share Invoice"))
        }
    }

    private fun downloadInvoicePdf(showToast: Boolean): Uri? {
        val bitmap = getFullInvoiceBitmap() ?: return null
        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDoc.finishPage(page)

        val fileName = "Invoice_${BookingUi.shortId(currentBookingId).removePrefix("#")}.pdf"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = requireContext().contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            uri?.let { resolver ->
                requireContext().contentResolver.openOutputStream(resolver)?.use { pdfDoc.writeTo(it) }
            }
            if (showToast) Toast.makeText(context, "Saved to Downloads", Toast.LENGTH_SHORT).show()
            uri
        } else {
            @Suppress("DEPRECATION")
            val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
            pdfDoc.writeTo(FileOutputStream(file))
            if (showToast) Toast.makeText(context, "Saved to ${file.absolutePath}", Toast.LENGTH_SHORT).show()
            Uri.fromFile(file)
        }
    }

    private fun getFullInvoiceBitmap(): Bitmap? {
        val sv = view?.findViewById<NestedScrollView>(R.id.nestedScrollView) ?: return null
        val child = sv.getChildAt(0) ?: return null

        if (child.width <= 0 || child.height <= 0) {
            Toast.makeText(context, "Layout not ready. Please try again.", Toast.LENGTH_SHORT).show()
            return null
        }

        return try {
            val bitmap = Bitmap.createBitmap(child.width, child.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            child.draw(canvas)
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error generating invoice: ${e.message}", Toast.LENGTH_SHORT).show()
            null
        }
    }
}