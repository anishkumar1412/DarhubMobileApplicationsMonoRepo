package com.darhub.darhubfarmer.ui.fragments.payments

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository

/**
 * SprayingReportFragment: Displays the comprehensive post-flight telemetry report.
 * Includes drone stats, coverage maps, pilot details, and captured field photos.
 * Now connected to the Central Brain (MainRepository).
 */
class SprayingReportFragment : Fragment(R.layout.fragment_spraying_report) {

    private lateinit var rvPhotos: RecyclerView
    private lateinit var photosAdapter: PhotosAdapter
    private var currentBookingId: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentBookingId = arguments?.getString("BOOKING_ID") ?: "BK2505222001"

        setupClickListeners(view)
        loadReportData(view, currentBookingId)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        view.findViewById<View>(R.id.btnDownloadReport)?.setOnClickListener {
            val fragment = com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment()
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", currentBookingId)
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnViewAllPhotos)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Photo Gallery...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnContactSupport)?.setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Support...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadReportData(view: View, bookingId: String) {
        // Fetch original transaction/booking from central brain
        val transaction = MainRepository.getTransactionById(bookingId)
        val order = MainRepository.getOrderById(bookingId)

        // Map data to the internal Report Model
        val model = SprayingReportModel(
            bookingId = bookingId,
            serviceName = order?.title ?: transaction?.title ?: "Drone Spraying",
            status = order?.paymentStatus ?: transaction?.status ?: "Completed",
            dateTime = order?.date ?: transaction?.date ?: "N/A",
            location = order?.location ?: "Field A • 12.5 Acres",
            amount = order?.totalAmount ?: transaction?.amount ?: "₹0",
            serviceImage = transaction?.imageRes ?: R.drawable.img_drone_field_banner,

            acresCovered = "12.5",
            solutionUsed = "10.0 L",
            duration = "25 Min",
            distanceCovered = "3.2 km",
            coveragePercent = "100%",

            droneModel = order?.droneName ?: "Aero Mark X100",
            spraySolutionStr = "Recommended Mix",
            applicationRate = "0.8 L/acre",
            nozzleType = "Twin Flat Nozzle",
            flightHeight = "3.0 m",
            flightSpeed = "6.5 m/s",
            weatherCondition = "Clear",
            temperature = "28°C",
            windSpeed = "12 km/h",

            photosList = listOf(R.drawable.img_slider_1, R.drawable.img_slider_6, R.drawable.img_slider_1, R.drawable.img_slider_6),

            pilotName = order?.pilotName ?: "Ramesh Kumar",
            pilotPhone = "+91 98765 43210",
            pilotImage = R.drawable.person_1,
            batteryEndState = "100%"
        )

        bindDataToUI(view, model)
        setupPhotosRecyclerView(view, model.photosList)
    }

    @SuppressLint("SetTextI18n")
    private fun bindDataToUI(view: View, model: SprayingReportModel) {
        // --- Header ---
        view.findViewById<ImageView>(R.id.ivServiceThumb).setImageResource(model.serviceImage)
        view.findViewById<TextView>(R.id.tvTransactionStatus).text = model.status
        view.findViewById<TextView>(R.id.tvServiceName).text = model.serviceName
        view.findViewById<TextView>(R.id.tvBookingId).text = "Booking ID: ${model.bookingId}"
        view.findViewById<TextView>(R.id.tvDate).text = model.dateTime
        view.findViewById<TextView>(R.id.tvLocation).text = model.location
        view.findViewById<TextView>(R.id.tvTotalAmount).text = model.amount

        // --- Spraying Summary ---
        view.findViewById<TextView>(R.id.tvSummaryAcres).text = model.acresCovered
        view.findViewById<TextView>(R.id.tvSummarySolution).text = model.solutionUsed
        view.findViewById<TextView>(R.id.tvSummaryDuration).text = model.duration
        view.findViewById<TextView>(R.id.tvSummaryDistance).text = model.distanceCovered
        view.findViewById<TextView>(R.id.tvSummaryCoverage).text = model.coveragePercent

        // --- Spray Details (Included Rows) ---
        bindRow(view, R.id.rowDroneModel, R.drawable.ic_drone_active, getString(R.string.label_drone_type), model.droneModel)
        bindRow(view, R.id.rowSpraySolution, R.drawable.ic_spray_coverage, getString(R.string.label_spray_solution), model.spraySolutionStr)
        bindRow(view, R.id.rowAppRate, R.drawable.ic_refresh, getString(R.string.label_application_rate), model.applicationRate)
        bindRow(view, R.id.rowNozzle, R.drawable.ic_target, getString(R.string.label_nozzle_type), model.nozzleType)
        bindRow(view, R.id.rowFlightHeight, R.drawable.ic_arrow_up, getString(R.string.label_flight_height), model.flightHeight)
        bindRow(view, R.id.rowFlightSpeed, R.drawable.ic_clock, getString(R.string.label_flight_speed), model.flightSpeed)
        bindRow(view, R.id.rowWeather, R.drawable.ic_weather_sun_cloud, getString(R.string.label_weather_condition), model.weatherCondition)
        bindRow(view, R.id.rowTemp, R.drawable.ic_report, getString(R.string.label_temperature), model.temperature)
        bindRow(view, R.id.rowWind, R.drawable.ic_wind_power, getString(R.string.label_wind_speed), model.windSpeed)

        // --- Photos Title ---
        view.findViewById<TextView>(R.id.tvPhotosTitle).text = getString(R.string.title_photos_captured, model.photosList.size.toString())

        // --- Pilot & Equipment ---
        view.findViewById<ImageView>(R.id.ivPilot).setImageResource(model.pilotImage)
        view.findViewById<TextView>(R.id.tvPilotName).text = model.pilotName
        view.findViewById<TextView>(R.id.tvPilotPhone).text = model.pilotPhone

        view.findViewById<View>(R.id.btnCallPilot).setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_DIAL).apply { data = Uri.parse("tel:${model.pilotPhone.replace(" ", "")}") }
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "Cannot open dialer", Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<TextView>(R.id.tvEquipDrone).text = model.droneModel
        view.findViewById<TextView>(R.id.tvEquipBattery).text = model.batteryEndState
    }

    private fun bindRow(parent: View, rowId: Int, iconRes: Int, label: String, value: String) {
        val rowView = parent.findViewById<View>(rowId)
        rowView.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(iconRes)
        rowView.findViewById<TextView>(R.id.tvDetailLabel).text = label
        rowView.findViewById<TextView>(R.id.tvDetailValue).text = value
    }

    private fun setupPhotosRecyclerView(view: View, photos: List<Int>) {
        rvPhotos = view.findViewById(R.id.rvPhotos)
        photosAdapter = PhotosAdapter(photos) { position ->
            Toast.makeText(requireContext(), "Opening full image $position", Toast.LENGTH_SHORT).show()
        }
        rvPhotos.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvPhotos.adapter = photosAdapter
    }

    // --- Data Layer ---

    private fun getMockReportData(id: String): SprayingReportModel {
        return SprayingReportModel(
            bookingId = id,
            serviceName = "Rice Spraying Service",
            status = "Completed",
            dateTime = "22 May 2026, 08:30 AM",
            location = "Field A • 12.5 Acres",
            amount = "₹2,800",
            serviceImage = R.drawable.img_drone_field_banner,

            acresCovered = "12.5",
            solutionUsed = "10.0 L",
            duration = "25 Min",
            distanceCovered = "3.2 km",
            coveragePercent = "100%",

            droneModel = "Aero Mark X100",
            spraySolutionStr = "Recommended Mix",
            applicationRate = "0.8 L/acre",
            nozzleType = "Twin Flat Nozzle",
            flightHeight = "3.0 m",
            flightSpeed = "6.5 m/s",
            weatherCondition = "Clear",
            temperature = "28°C",
            windSpeed = "12 km/h",

            photosList = listOf(R.drawable.img_slider_1, R.drawable.img_slider_6, R.drawable.img_slider_1, R.drawable.img_slider_6),

            pilotName = "Ramesh Kumar",
            pilotPhone = "+91 98765 43210",
            pilotImage = R.drawable.person_1,
            batteryEndState = "100%"
        )
    }

    data class SprayingReportModel(
        val bookingId: String, val serviceName: String, val status: String, val dateTime: String,
        val location: String, val amount: String, val serviceImage: Int,

        val acresCovered: String, val solutionUsed: String, val duration: String,
        val distanceCovered: String, val coveragePercent: String,

        val droneModel: String, val spraySolutionStr: String, val applicationRate: String,
        val nozzleType: String, val flightHeight: String, val flightSpeed: String,
        val weatherCondition: String, val temperature: String, val windSpeed: String,

        val photosList: List<Int>,

        val pilotName: String, val pilotPhone: String, val pilotImage: Int, val batteryEndState: String
    )

    // --- Simple Photos Adapter ---
    inner class PhotosAdapter(
        private val images: List<Int>,
        private val onClick: (Int) -> Unit
    ) : RecyclerView.Adapter<PhotosAdapter.PhotoViewHolder>() {

        inner class PhotoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val img: ImageView = view.findViewById(R.id.ivCapturedPhoto)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_photo_captured, parent, false)
            return PhotoViewHolder(view)
        }

        override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
            holder.img.setImageResource(images[position])
            holder.itemView.setOnClickListener { onClick(position) }
        }

        override fun getItemCount() = images.size
    }
}