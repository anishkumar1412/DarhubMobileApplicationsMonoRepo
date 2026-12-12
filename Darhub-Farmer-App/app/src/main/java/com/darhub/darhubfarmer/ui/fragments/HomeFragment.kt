package com.darhub.darhubfarmer.ui.fragments

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.HomeSummary
import com.darhub.darhubfarmer.ui.adapters.ImageSliderAdapter
import com.darhub.darhubfarmer.ui.fragments.offers.SpecialOfferFragment
import com.darhub.darhubfarmer.ui.fragments.orders.OrderDetailsFragment
import com.darhub.darhubfarmer.ui.fragments.orders.OrdersViewModel
import com.darhub.darhubfarmer.ui.fragments.payments.PaymentHistoryFragment
import com.darhub.darhubfarmer.ui.home.CropAdvisoryFragment
import com.darhub.darhubfarmer.ui.home.booking.SavedFarmsBottomSheet
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.utils.SessionManager
import com.google.android.gms.location.LocationServices
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.imageview.ShapeableImageView
import java.util.Calendar

/**
 * HomeFragment: The main dashboard of the application.
 * Handles dynamic greetings, backend-driven farm overviews, active telemetry navigation,
 * location-aware weather fetching, and fully dynamic auto-scrolling Recycler lists.
 */
class HomeFragment : Fragment(R.layout.fragment_home) {

    // --- Core UI References ---
    private lateinit var tvGreeting: TextView
    private lateinit var tvFarmerName: TextView
    private lateinit var tvFarmerLocation: TextView
    private lateinit var ivFarmerProfile: ShapeableImageView
    private lateinit var viewPagerHero: ViewPager2

    private lateinit var tvStatAcresValue: TextView
    private lateinit var tvStatCropsValue: TextView
    private lateinit var tvStatUpcomingValue: TextView
    private lateinit var tvStatCompletedValue: TextView

    // --- Weather Card References ---
    private lateinit var layoutWeatherActive: LinearLayout
    private lateinit var layoutWeatherError: LinearLayout
    private lateinit var tvWeatherLoc: TextView
    private lateinit var tvWeatherTemp: TextView
    private lateinit var tvWeatherCond: TextView
    private lateinit var tvWeatherHum: TextView
    private lateinit var tvWeatherWind: TextView
    private lateinit var tvWeatherErrorTitle: TextView
    private lateinit var tvWeatherErrorDesc: TextView

    // --- Dynamic List References ---
    private lateinit var rvDroneProducts: RecyclerView
    private lateinit var rvPartners: RecyclerView
    private lateinit var rvVideoGuides: RecyclerView
    private lateinit var rvBlogs: RecyclerView
    private lateinit var rvTestimonials: RecyclerView

    // --- Handlers & Services ---
    private val mainHandler = Handler(Looper.getMainLooper())
    private val fusedLocationClient by lazy { LocationServices.getFusedLocationProviderClient(requireContext()) }
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var sessionManager: SessionManager
    private lateinit var ordersViewModel: OrdersViewModel
    private lateinit var appViewModel: AppViewModel
    
    // BroadcastReceiver to listen for GPS status changes
    private val gpsReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: android.content.Intent?) {
            if (intent?.action == LocationManager.PROVIDERS_CHANGED_ACTION) {
                checkAndFetchWeather()
            }
        }
    }

    // Efficient single-handler auto-scroller
    private val autoScrollRunnable = object : Runnable {
        override fun run() {
            if (!isAdded || !isResumed) return
            
            // Perform one pixel scroll on all active horizontal recyclers
            scrollOneStep(rvDroneProducts, 1)
            scrollOneStep(rvPartners, 1)
            scrollOneStep(rvVideoGuides, 1)
            scrollOneStep(rvBlogs, 1)
            scrollOneStep(rvTestimonials, 1)
            
            mainHandler.postDelayed(this, 35) // Smooth 30fps-ish scroll
        }
    }

    private fun scrollOneStep(rv: RecyclerView?, amount: Int) {
        if (rv?.adapter != null && rv.adapter!!.itemCount > 0) {
            if (!rv.canScrollHorizontally(1)) {
                rv.scrollToPosition(0)
            } else {
                rv.scrollBy(amount, 0)
            }
        }
    }

    // Auto-Slider Logic (Hero Banner)
    private val sliderRunnable = Runnable {
        if (isAdded && ::viewPagerHero.isInitialized) {
            val totalItems = viewPagerHero.adapter?.itemCount ?: 0
            if (totalItems > 0) {
                val nextItem = (viewPagerHero.currentItem + 1) % totalItems
                viewPagerHero.currentItem = nextItem
            }
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) checkAndFetchWeather() else showWeatherError(getString(R.string.weather_state_denied), getString(R.string.weather_state_allow))
    }

    private var notificationBell: com.darhub.darhubfarmer.notifications.NotificationBell? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        notificationBell = com.darhub.darhubfarmer.notifications.NotificationBell(this, view.findViewById(R.id.layoutBell), view.findViewById(R.id.tvBellBadge))

        sharedPreferences = requireContext().getSharedPreferences("DarhubPrefs", Context.MODE_PRIVATE)
        sessionManager = SessionManager(requireContext())
        
        // Connect to ViewModels (Bridges)
        ordersViewModel = ViewModelProvider(requireActivity())[OrdersViewModel::class.java]
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupDynamicProfile()
        setupHeroSlider()
        setupClickListeners(view)
        setupObservers()

        // Initialize dynamic lists
        setupDynamicRecyclerViews(view)

        checkAndFetchWeather()
    }

    private fun setupObservers() {
        // Watch the Central Brain for updates
        // There is no wallet on the server: the balance card is hidden instead of showing a made-up amount
        view?.findViewById<View>(R.id.tvWalletBalance)?.let { (it.parent?.parent?.parent as? View)?.visibility = View.GONE }

        appViewModel.currentWeather.observe(viewLifecycleOwner) { weather ->
            weather?.let { applyRealWeatherData(it) }
        }

        appViewModel.upcomingCount.observe(viewLifecycleOwner) { count ->
            tvStatUpcomingValue.text = count
        }

        appViewModel.upcomingCount.observe(viewLifecycleOwner) { count ->
            tvStatUpcomingValue.text = count
        }

        appViewModel.completedCount.observe(viewLifecycleOwner) { count ->
            tvStatCompletedValue.text = count
        }

        appViewModel.farmerName.observe(viewLifecycleOwner) { name ->
            tvFarmerName.text = name
        }

        appViewModel.farmerLocation.observe(viewLifecycleOwner) { location ->
            tvFarmerLocation.text = location
        }

        appViewModel.farmerProfileImage.observe(viewLifecycleOwner) { uriString ->
            if (!uriString.isNullOrEmpty()) {
                try {
                    ivFarmerProfile.setImageURI(Uri.parse(uriString))
                } catch (e: Exception) {
                    ivFarmerProfile.setImageResource(R.drawable.ic_person_filled)
                }
            } else {
                ivFarmerProfile.setImageResource(R.drawable.ic_person_filled)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        notificationBell?.refresh()
        mainHandler.postDelayed(sliderRunnable, 3000)
        mainHandler.post(autoScrollRunnable) // Start the auto-scroll loop
        
        // Register GPS status listener
        requireContext().registerReceiver(gpsReceiver, android.content.IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION))
        checkAndFetchWeather()
    }

    override fun onPause() {
        super.onPause()
        mainHandler.removeCallbacks(sliderRunnable)
        mainHandler.removeCallbacks(autoScrollRunnable) // Stop the auto-scroll loop
        
        // Unregister GPS status listener
        requireContext().unregisterReceiver(gpsReceiver)
    }

    private fun initViews(view: View) {
        tvGreeting = view.findViewById(R.id.tvGreeting)
        tvFarmerName = view.findViewById(R.id.tvFarmerName)
        tvFarmerLocation = view.findViewById(R.id.tvFarmerLocation)
        ivFarmerProfile = view.findViewById(R.id.ivFarmerProfile)
        viewPagerHero = view.findViewById(R.id.viewPagerHero)

        tvStatAcresValue = view.findViewById(R.id.tvStatAcresValue)
        tvStatCropsValue = view.findViewById(R.id.tvStatCropsValue)
        tvStatUpcomingValue = view.findViewById(R.id.tvStatUpcomingValue)
        tvStatCompletedValue = view.findViewById(R.id.tvStatCompletedValue)

        layoutWeatherActive = view.findViewById(R.id.layoutWeatherActive)
        layoutWeatherError = view.findViewById(R.id.layoutWeatherError)
        tvWeatherLoc = view.findViewById(R.id.tvWeatherLoc)
        tvWeatherTemp = view.findViewById(R.id.tvWeatherTemp)
        tvWeatherCond = view.findViewById(R.id.tvWeatherCond)
        tvWeatherHum = view.findViewById(R.id.tvWeatherHum)
        tvWeatherWind = view.findViewById(R.id.tvWeatherWind)
        tvWeatherErrorTitle = view.findViewById(R.id.tvWeatherErrorTitle)
        tvWeatherErrorDesc = view.findViewById(R.id.tvWeatherErrorDesc)

        rvDroneProducts = view.findViewById(R.id.rvDroneProducts)
        rvPartners = view.findViewById(R.id.rvPartners)
        rvVideoGuides = view.findViewById(R.id.rvVideoGuides)
        rvBlogs = view.findViewById(R.id.rvBlogs)
        rvTestimonials = view.findViewById(R.id.rvTestimonials)
    }

    // ==========================================
    // RECYCLER VIEW & AUTO-SCROLL LOGIC
    // ==========================================

    private fun setupDynamicRecyclerViews(view: View) {
        // 1. Drone Products
        val mockProducts = listOf(
            ProductModel("DarDrone X1", "High Efficiency", R.drawable.img_slider_1),
            ProductModel("DarDrone Pro", "Precision Sensors", R.drawable.img_slider_6),
            ProductModel("DarDrone Long", "Long Range", R.drawable.img_slider_1),
            ProductModel("DarDrone X1", "High Efficiency", R.drawable.img_slider_1),
            ProductModel("DarDrone Pro", "Precision Sensors", R.drawable.img_slider_6),
            ProductModel("DarDrone Long", "Long Range", R.drawable.img_slider_1)
        )
        rvDroneProducts.adapter = GenericAdapter(mockProducts, R.layout.item_drone_product) { itemView, item ->
            itemView.findViewById<TextView>(R.id.tvProductName)?.text = item.name
            itemView.findViewById<TextView>(R.id.tvProductTag)?.text = item.tag
            itemView.findViewById<ImageView>(R.id.ivProductImage)?.setImageResource(item.imageRes)
        }

        // 2. Partners
        val mockPartners = listOf(R.drawable.ppl, R.drawable.ipl, R.drawable.nrri, R.drawable.hi, R.drawable.ouat)
        rvPartners.adapter = GenericAdapter(mockPartners, R.layout.item_partner) { itemView, item ->
            itemView.findViewById<ImageView>(R.id.ivPartnerLogo)?.setImageResource(item)
        }

        // 3. Video Guides
        view.findViewById<View>(R.id.btnViewAllVideos)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.darhub.darhubfarmer.ui.home.VideoGuideListFragment())
                .addToBackStack("video_list")
                .commit()
        }

        val mockVideos = listOf(
            VideoModel("Kisan Drone Operator\nE-Learning", R.drawable.img_slider_1),
            VideoModel("How to Use the App", R.drawable.img_slider_6),
            VideoModel("Kisan Drone Operator\nE-Learning", R.drawable.img_slider_1),
            VideoModel("How to Use the App", R.drawable.img_slider_6)
        )
        rvVideoGuides.adapter = GenericAdapter(mockVideos, R.layout.item_video_guide) { itemView, item ->
            itemView.findViewById<TextView>(R.id.tvVideoTitle)?.text = item.title
            itemView.findViewById<ImageView>(R.id.ivVideoThumb)?.setImageResource(item.thumb)
        }

        // 4. Blogs
        view.findViewById<View>(R.id.btnViewAllBlogs)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.darhub.darhubfarmer.ui.home.BlogListFragment())
                .addToBackStack("blog_list")
                .commit()
        }

        val mockBlogs = listOf(
            BlogModel("Drone Mission: Transforming Indian Agriculture", R.drawable.img_slider_1),
            BlogModel("Precision Agriculture: The Future of Farming", R.drawable.img_slider_6),
            BlogModel("Drone Mission: Transforming Indian Agriculture", R.drawable.img_slider_1),
            BlogModel("Precision Agriculture: The Future of Farming", R.drawable.img_slider_6)
        )
        rvBlogs.adapter = GenericAdapter(mockBlogs, R.layout.item_blog) { itemView, item ->
            itemView.findViewById<TextView>(R.id.tvBlogTitle)?.text = item.title
            itemView.findViewById<ImageView>(R.id.ivBlogThumb)?.setImageResource(item.thumb)
        }

        // 5. Testimonials
        val mockTestimonials = listOf(
            TestimonialModel("Increased my yield by 20%!", R.drawable.person_1),
            TestimonialModel("Smooth booking, great service!", R.drawable.person_2),
            TestimonialModel("Increased my yield by 20%!", R.drawable.person_1),
            TestimonialModel("Smooth booking, great service!", R.drawable.person_2)
        )
        rvTestimonials.adapter = GenericAdapter(mockTestimonials, R.layout.item_testimonial) { itemView, item ->
            itemView.findViewById<TextView>(R.id.tvTestimonialQuote)?.text = item.quote
            itemView.findViewById<ImageView>(R.id.ivTestimonialPerson)?.setImageResource(item.imageRes)
        }
    }

    // ==========================================
    // CORE LOGIC & DATA INJECTION
    // ==========================================

    @SuppressLint("SetTextI18n")
    private fun setupDynamicProfile() {
        val user = sessionManager.getUserDetails()
        
        // Push local session data to the Central Brain (AppViewModel)
        // This ensures all fragments observing the ViewModel stay in sync.
        appViewModel.syncProfile(
            name = user.name,
            location = user.location,
            phone = user.phone,
            email = user.email,
            profileImage = user.profileImage
        )

        // Real numbers arrive from the server (appViewModel.homeSummary); a dash until then
        tvStatAcresValue.text = "–"
        tvStatCropsValue.text = "–"
        tvStatUpcomingValue.text = "–"
        tvStatCompletedValue.text = "–"
        appViewModel.homeSummary.observe(viewLifecycleOwner) { s ->
            if (s == null) return@observe
            tvStatAcresValue.text = String.format(java.util.Locale.US, "%.1f", s.totalAcres)
            tvStatCropsValue.text = s.activeCrops.toString()
            tvStatUpcomingValue.text = s.upcomingBookings.toString()
            tvStatCompletedValue.text = s.completedBookings.toString()
        }
        appViewModel.loadHomeSummary()

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        tvGreeting.text = when (hour) {
            in 0..11 -> getString(R.string.greeting_morning)
            in 12..16 -> getString(R.string.greeting_afternoon)
            in 17..20 -> getString(R.string.greeting_evening)
            else -> getString(R.string.greeting_night)
        }
    }

    private fun setupHeroSlider() {
        val sliderImages = listOf(R.drawable.img_drone_field_banner, R.drawable.img_slider_1, R.drawable.img_slider_6)
        viewPagerHero.adapter = ImageSliderAdapter(sliderImages)
        viewPagerHero.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                mainHandler.removeCallbacks(sliderRunnable)
                mainHandler.postDelayed(sliderRunnable, 3000)
            }
        })
    }

    private fun setupClickListeners(view: View) {
        val openBookingFlow = View.OnClickListener { navigateToBottomTab(R.id.nav_book) }
        view.findViewById<View>(R.id.btnHeroBookService)?.setOnClickListener(openBookingFlow)
        view.findViewById<View>(R.id.cardNavBookSpraying)?.setOnClickListener(openBookingFlow)

        view.findViewById<View>(R.id.cardPromoBanner)?.setOnClickListener {
            val fragment = SpecialOfferFragment()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.cardNavMyBookings)?.setOnClickListener { navigateToBottomTab(R.id.nav_orders) }

        view.findViewById<View>(R.id.cardNavCropAdvisory)?.setOnClickListener {
            val fragment = CropAdvisoryFragment()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.cardAdvisoryWidget)?.setOnClickListener {
            val fragment = CropAdvisoryFragment()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.cardStatUpcoming)?.setOnClickListener {
            ordersViewModel.setSelectedTab(0)
            navigateToBottomTab(R.id.nav_orders)
        }

        view.findViewById<View>(R.id.cardStatCompleted)?.setOnClickListener {
            ordersViewModel.setSelectedTab(2)
            navigateToBottomTab(R.id.nav_orders)
        }

        view.findViewById<View>(R.id.cardStatAcres)?.setOnClickListener {
            SavedFarmsBottomSheet { farm -> Toast.makeText(context, "Farm: ${farm.name} selected", Toast.LENGTH_SHORT).show() }
                .show(parentFragmentManager, "SavedFarmsBottomSheet")
        }

        view.findViewById<View>(R.id.cardUpcomingService)?.setOnClickListener {
            val fragment = OrderDetailsFragment()
            val bundle = Bundle().apply { putString("BOOKING_ID", "DRN-115-A") }
            fragment.arguments = bundle
            requireActivity().supportFragmentManager.beginTransaction().replace(R.id.fragmentContainer, fragment).addToBackStack(null).commit()
        }

        view.findViewById<View>(R.id.cardNavPaymentHistory)?.setOnClickListener {
            val fragment = PaymentHistoryFragment()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnViewAllTestimonials)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.darhub.darhubfarmer.ui.home.TestimonialsFragment())
                .addToBackStack("testimonials")
                .commit()
        }

        view.findViewById<View>(R.id.cardWeatherWidget)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.darhub.darhubfarmer.ui.home.WeatherDetailFragment())
                .addToBackStack(null)
                .commit()
        }

        setupContactSection(view)
    }

    private fun navigateToBottomTab(navId: Int) {
        try {
            val bottomNav = requireActivity().findViewById<BottomNavigationView>(R.id.bottomNavigationView)
            bottomNav?.selectedItemId = navId
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // ==========================================
    // WEATHER STATE MACHINE
    // ==========================================

    @SuppressLint("MissingPermission", "SetTextI18n")
    private fun checkAndFetchWeather() {
        if (!isGpsEnabled()) {
            showWeatherError(getString(R.string.weather_state_off), "Location is currently turned off.")
            return
        }
        if (!hasLocationPermission()) {
            requestPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            return
        }

        layoutWeatherError.visibility = View.GONE
        layoutWeatherActive.visibility = View.VISIBLE
        tvWeatherLoc.text = getString(R.string.weather_state_locating)

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                appViewModel.fetchWeather(location.latitude, location.longitude)
            } else {
                // If lastLocation is null, request a fresh update
                val locationRequest = com.google.android.gms.location.LocationRequest.create().apply {
                    priority = com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY
                    interval = 1000
                }
                fusedLocationClient.requestLocationUpdates(locationRequest, object : com.google.android.gms.location.LocationCallback() {
                    override fun onLocationResult(p0: com.google.android.gms.location.LocationResult) {
                        p0.lastLocation?.let { 
                            appViewModel.fetchWeather(it.latitude, it.longitude)
                            fusedLocationClient.removeLocationUpdates(this)
                        }
                    }
                }, Looper.getMainLooper())
            }
        }.addOnFailureListener {
            showWeatherError("Error", "Unable to find location.")
        }
    }

    @SuppressLint("SetTextI18n")
    private fun applyRealWeatherData(weather: com.darhub.darhubfarmer.data.network.CurrentWeatherResponse) {
        layoutWeatherError.visibility = View.GONE
        layoutWeatherActive.visibility = View.VISIBLE
        tvWeatherLoc.text = weather.name // Exact City Name from API
        tvWeatherTemp.text = "${weather.main.temp.toInt()}°C"
        tvWeatherCond.text = weather.weather.firstOrNull()?.main ?: "Clear"
        tvWeatherHum.text = "${weather.main.humidity}%"
        tvWeatherWind.text = "${weather.wind.speed} km/h"
    }

    private fun showWeatherError(title: String, desc: String) {
        layoutWeatherActive.visibility = View.GONE
        layoutWeatherError.visibility = View.VISIBLE
        tvWeatherErrorTitle.text = title
        tvWeatherErrorDesc.text = desc
    }

    // ==========================================
// CONTACT SECTION LOGIC
// ==========================================

    private fun setupContactSection(view: View) {

        // --- Social Media Icon Click Handlers ---
        // Replace URLs with actual company page URLs
        view.findViewById<View>(R.id.btnSocialInsta)?.setOnClickListener {
            openUrl("https://www.instagram.com/o_m_242584/")
        }
        view.findViewById<View>(R.id.btnSocialFb)?.setOnClickListener {
            openUrl("https://www.youtube.com/@darubrahmaautomationrobotic5714")
        }
        view.findViewById<View>(R.id.btnSocialLinked)?.setOnClickListener {
            openUrl("www.linkedin.com/in/om-dhengle")
        }

        // --- Call Support Button ---
        view.findViewById<View>(R.id.btnCallSupport)?.setOnClickListener {
            try {
                val intent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                    data = android.net.Uri.parse("tel:+919853248979")
                }
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_no_dialer), Toast.LENGTH_SHORT).show()
            }
        }

        // --- Email Us Button ---
        view.findViewById<View>(R.id.btnEmailUs)?.setOnClickListener {
            try {
                val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                    data = android.net.Uri.parse("mailto:support@darubrahma.com") // Replace with support email
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "Support Request - DarHub Farmer App")
                }
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), getString(R.string.error_no_email_app), Toast.LENGTH_SHORT).show()
            }
        }

        // --- Contact Form Submit ---
        view.findViewById<View>(R.id.btnSubmitContact)?.setOnClickListener {
            submitContactForm(view)
        }
    }

    private fun submitContactForm(view: View) {
        val etName = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etContactName)
        val etEmail = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etContactEmail)
        val etMobile = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etContactMobile)
        val etMessage = view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etContactMessage)
        val cbPrivacy = view.findViewById<android.widget.CheckBox>(R.id.cbPrivacy)

        val name = etName?.text?.toString()?.trim() ?: ""
        val email = etEmail?.text?.toString()?.trim() ?: ""
        val mobile = etMobile?.text?.toString()?.trim() ?: ""
        val message = etMessage?.text?.toString()?.trim() ?: ""

        // Validation
        if (name.isEmpty()) {
            etName?.error = getString(R.string.error_name_required)
            etName?.requestFocus()
            return
        }
        if (mobile.isEmpty() || mobile.length != 10) {
            etMobile?.error = "Enter a valid 10-digit mobile number"
            etMobile?.requestFocus()
            return
        }
        // Email is optional — only validate format if user has typed something
        if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail?.error = getString(R.string.error_email_invalid)
            etEmail?.requestFocus()
            return
        }
        if (message.isEmpty()) {
            etMessage?.error = getString(R.string.error_message_required)
            etMessage?.requestFocus()
            return
        }
        if (cbPrivacy?.isChecked == false) {
            Toast.makeText(requireContext(), getString(R.string.error_privacy_required), Toast.LENGTH_SHORT).show()
            return
        }

        // TODO: Replace this block with actual API call when backend is ready
        // val payload = mapOf("name" to name, "mobile" to mobile, "email" to email, "message" to message)
        // apiService.submitContactForm(payload)

        // Clear form
        etName?.text?.clear()
        etEmail?.text?.clear()
        etMobile?.text?.clear()
        etMessage?.text?.clear()
        cbPrivacy?.isChecked = false

        Toast.makeText(requireContext(), getString(R.string.success_message_sent), Toast.LENGTH_SHORT).show()
    }

    private fun openUrl(url: String) {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
        }
    }

    private fun hasLocationPermission() = ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    private fun isGpsEnabled() = (requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager).isProviderEnabled(LocationManager.GPS_PROVIDER) || (requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager).isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    // ==========================================
    // DATA MODELS & GENERIC ADAPTER
    // ==========================================

    data class ProductModel(val name: String, val tag: String, val imageRes: Int)
    data class VideoModel(val title: String, val thumb: Int)
    data class BlogModel(val title: String, val thumb: Int)
    data class TestimonialModel(val quote: String, val imageRes: Int)

    /**
     * A highly reusable generic adapter for simple lists.
     * Uses an internal SparseArray to cache view references for performance.
     */
    inner class GenericAdapter<T>(
        private val items: List<T>,
        private val layoutRes: Int,
        private val bind: (View, T) -> Unit
    ) : RecyclerView.Adapter<GenericAdapter<T>.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            bind(holder.itemView, items[position])
        }

        override fun getItemCount() = items.size
    }
}
