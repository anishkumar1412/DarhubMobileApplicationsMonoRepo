package com.darhub.krishikart.ui.view

import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.NotificationItem
import com.darhub.krishikart.data.model.NotificationType
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentNotificationsBinding
import com.darhub.krishikart.ui.adapter.NotificationsAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class NotificationsFragment : Fragment() {

    private var _binding: FragmentNotificationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MainViewModel
    private var selectedTabIndex = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupTabClickListeners()

        // Fetch latest backend orders if token is present
        val token = SessionManager(requireContext()).getAccessToken()
        if (!token.isNullOrEmpty()) {
            viewModel.fetchMyOrdersFromApi(token)
        }

        // Observe orders to dynamically update notifications when delivery status changes
        viewModel.orderHistory.observe(viewLifecycleOwner) {
            refreshTabContent()
        }

        selectTab(0)
        refreshTabContent()

        binding.btnMarkAllRead.setOnClickListener {
            viewModel.clearNotifications()
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupTabClickListeners() {
        binding.tabAll.setOnClickListener {
            selectTab(0)
            refreshTabContent()
        }
        
        binding.tabOrders.setOnClickListener {
            selectTab(1)
            refreshTabContent()
        }

        binding.tabOffers.setOnClickListener {
            selectTab(2)
            refreshTabContent()
        }

        binding.tabAccount.setOnClickListener {
            selectTab(3)
            refreshTabContent()
        }

        binding.tabUpdates.setOnClickListener {
            selectTab(4)
            refreshTabContent()
        }
    }

    private fun selectTab(index: Int) {
        selectedTabIndex = index
        val green = ContextCompat.getColor(requireContext(), R.color.primary_green)
        val gray = ContextCompat.getColor(requireContext(), R.color.text_gray)
        
        // Reset all tabs
        binding.tvTabAll.setTextColor(gray)
        binding.tvTabAll.setTypeface(null, Typeface.NORMAL)
        binding.indicatorAll.visibility = View.INVISIBLE
        
        binding.tvTabOrders.setTextColor(gray)
        binding.tvTabOrders.setTypeface(null, Typeface.NORMAL)
        binding.indicatorOrders.visibility = View.INVISIBLE

        binding.tvTabOffers.setTextColor(gray)
        binding.tvTabOffers.setTypeface(null, Typeface.NORMAL)
        binding.indicatorOffers.visibility = View.INVISIBLE

        binding.tvTabAccount.setTextColor(gray)
        binding.tvTabAccount.setTypeface(null, Typeface.NORMAL)
        binding.indicatorAccount.visibility = View.INVISIBLE

        binding.tvTabUpdates.setTextColor(gray)
        binding.tvTabUpdates.setTypeface(null, Typeface.NORMAL)
        binding.indicatorUpdates.visibility = View.INVISIBLE

        when(index) {
            0 -> {
                binding.tvTabAll.setTextColor(green)
                binding.tvTabAll.setTypeface(null, Typeface.BOLD)
                binding.indicatorAll.visibility = View.VISIBLE
            }
            1 -> {
                binding.tvTabOrders.setTextColor(green)
                binding.tvTabOrders.setTypeface(null, Typeface.BOLD)
                binding.indicatorOrders.visibility = View.VISIBLE
            }
            2 -> {
                binding.tvTabOffers.setTextColor(green)
                binding.tvTabOffers.setTypeface(null, Typeface.BOLD)
                binding.indicatorOffers.visibility = View.VISIBLE
            }
            3 -> {
                binding.tvTabAccount.setTextColor(green)
                binding.tvTabAccount.setTypeface(null, Typeface.BOLD)
                binding.indicatorAccount.visibility = View.VISIBLE
            }
            4 -> {
                binding.tvTabUpdates.setTextColor(green)
                binding.tvTabUpdates.setTypeface(null, Typeface.BOLD)
                binding.indicatorUpdates.visibility = View.VISIBLE
            }
        }
    }

    private fun refreshTabContent() {
        when (selectedTabIndex) {
            0 -> showAllTab()
            1 -> showOrdersTab()
            2 -> showOffersTab()
            3 -> showOffersTab()
            4 -> showUpdatesTab()
            else -> showAllTab()
        }
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun buildNotificationsFromOrders(orders: List<Order>): List<NotificationItem> {
        return orders.mapIndexed { index, order ->
            val notifType = when (order.status) {
                OrderStatus.SHIPPED -> NotificationType.SHIPPED
                OrderStatus.DELIVERED -> NotificationType.DELIVERED
                OrderStatus.PROCESSING -> NotificationType.CONFIRMED
                OrderStatus.CANCELLED -> NotificationType.DELIVERY_UPDATE
                OrderStatus.TO_PAY -> NotificationType.DELIVERY_UPDATE
            }

            val title = when (order.status) {
                OrderStatus.SHIPPED -> getString(R.string.order_shipped_title)
                OrderStatus.DELIVERED -> getString(R.string.order_delivered_title)
                OrderStatus.PROCESSING -> "Order Confirmed"
                OrderStatus.CANCELLED -> "Order Cancelled"
                OrderStatus.TO_PAY -> "Payment Pending"
            }

            val statusLabel = when (order.status) {
                OrderStatus.SHIPPED -> "Shipped"
                OrderStatus.DELIVERED -> "Delivered"
                OrderStatus.PROCESSING -> "Processing"
                OrderStatus.CANCELLED -> "Cancelled"
                OrderStatus.TO_PAY -> "To Pay"
            }

            val message = when (order.status) {
                OrderStatus.SHIPPED -> getString(R.string.order_shipped_notif_msg, order.id)
                OrderStatus.DELIVERED -> getString(R.string.order_delivered_notif_msg, order.id)
                OrderStatus.PROCESSING -> "Order ${order.id} has been confirmed. We are preparing your shipment."
                OrderStatus.CANCELLED -> "Order ${order.id} was cancelled successfully. Refund status updated."
                OrderStatus.TO_PAY -> "Payment for order ${order.id} is pending. Complete payment now."
            }

            val timeDisplay = if (order.date.isNotBlank()) {
                if (order.time.isNotBlank()) "${order.date}, ${order.time}" else order.date
            } else "Today, 10:30 AM"

            val extraItems = if (order.items.size > 3) order.items.size - 3 else 0

            NotificationItem(
                id = "order-notif-$index-${order.id}",
                title = title,
                message = message,
                time = timeDisplay,
                type = notifType,
                isUnread = index == 0,
                hasThumbnails = order.items.isNotEmpty(),
                orderId = order.id,
                statusLabel = statusLabel,
                extraThumbnails = extraItems,
                cartItems = order.items
            )
        }
    }

    private fun showAllTab() {
        val realOrderNotifs = buildNotificationsFromOrders(viewModel.orderHistory.value ?: emptyList())
        val notifications = mutableListOf<NotificationItem>()

        notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_today)))
        
        if (realOrderNotifs.isNotEmpty()) {
            notifications.addAll(realOrderNotifs)
        } else {
            notifications.add(
                NotificationItem("1", getString(R.string.order_shipped_title), 
                    getString(R.string.order_shipped_notif_msg, "KK2505120897"), "10:30 AM", 
                    NotificationType.SHIPPED, isUnread = true, hasThumbnails = true, orderId = "KK2505120897", 
                    statusLabel = "Shipped", extraThumbnails = 2)
            )
        }

        notifications.add(
            NotificationItem("o1", getString(R.string.special_offer_title), 
                "Get 10% OFF up to ₹150 on your next order. Use code: KART10", "09:15 AM", 
                NotificationType.OFFER, isUnread = true, offerLabel1 = getString(R.string.offer_percent_off), offerLabel2 = getString(R.string.offer_up_to))
        )

        notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_yesterday)))
        
        if (realOrderNotifs.isEmpty()) {
            notifications.add(
                NotificationItem("2", getString(R.string.order_delivered_title), 
                    getString(R.string.order_delivered_notif_msg, "KK2505150876"), "Yesterday, 07:20 PM", 
                    NotificationType.DELIVERED, isUnread = false, hasThumbnails = true, orderId = "KK2505150876",
                    statusLabel = "Delivered", extraThumbnails = 1)
            )
        }

        notifications.add(
            NotificationItem("pd1", getString(R.string.price_drop_alert_title), 
                getString(R.string.price_drop_alert_msg, "Shade Net (75%)"), "Yesterday, 11:45 AM", 
                NotificationType.PRICE_DROP, isUnread = false)
        )

        notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_earlier)))
        notifications.add(
            NotificationItem("w1", getString(R.string.welcome_notif_title), 
                getString(R.string.welcome_notif_msg), "18 May, 2025", 
                NotificationType.WELCOME, isUnread = false)
        )

        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = NotificationsAdapter(notifications) { item ->
            handleNotificationClick(item)
        }
    }

    private fun handleNotificationClick(item: NotificationItem) {
        if (item.orderId != null) {
            val history = viewModel.orderHistory.value ?: emptyList()
            val matchedOrder = history.find { it.id == item.orderId || it.trackingId == item.orderId }
            val targetOrder = matchedOrder ?: Order(
                id = item.orderId,
                status = when(item.type) {
                    NotificationType.DELIVERED -> OrderStatus.DELIVERED
                    NotificationType.SHIPPED -> OrderStatus.SHIPPED
                    NotificationType.OUT_FOR_DELIVERY -> OrderStatus.SHIPPED 
                    NotificationType.CONFIRMED -> OrderStatus.PROCESSING
                    else -> OrderStatus.PROCESSING
                },
                date = item.time.split(",").firstOrNull() ?: "Today",
                time = item.time.split(",").lastOrNull()?.trim() ?: "10:30 AM",
                totalAmount = 720,
                items = item.cartItems ?: emptyList(),
                paymentStatus = "Paid",
                deliveryInfo = "Delivery in progress"
            )

            viewModel.selectOrderForPayment(targetOrder)
            if (targetOrder.status == OrderStatus.SHIPPED) {
                findNavController().navigate(R.id.trackOrderFragment)
            } else {
                findNavController().navigate(R.id.orderDetailFragment)
            }
        }
    }

    private fun showOrdersTab() {
        val realOrderNotifs = buildNotificationsFromOrders(viewModel.orderHistory.value ?: emptyList())
        val notifications = mutableListOf<NotificationItem>()

        notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Today"))
        if (realOrderNotifs.isNotEmpty()) {
            notifications.addAll(realOrderNotifs)
        } else {
            notifications.add(
                NotificationItem("1", "Order Shipped", 
                    "Your order has been shipped by Delhivery Express. Track your order now.", "10:30 AM", 
                    NotificationType.SHIPPED, isUnread = true, hasThumbnails = true, orderId = "KK2505120897", 
                    statusLabel = "Shipped", extraThumbnails = 2)
            )
            notifications.add(
                NotificationItem("2", "Order Delivered", 
                    "Your order has been delivered successfully. We hope you loved shopping with us!", "Yesterday, 07:20 PM", 
                    NotificationType.DELIVERED, isUnread = true, hasThumbnails = true, orderId = "KK2505150876",
                    statusLabel = "Delivered", extraThumbnails = 1)
            )
            notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Yesterday"))
            notifications.add(
                NotificationItem("3", "Order Out for Delivery", 
                    "Your order is out for delivery and will reach you soon.", "Yesterday, 11:20 AM", 
                    NotificationType.OUT_FOR_DELIVERY, isUnread = true, hasThumbnails = true, orderId = "KK2505180345",
                    statusLabel = "Out for Delivery", extraThumbnails = 1)
            )
            notifications.add(NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Earlier"))
            notifications.add(
                NotificationItem("4", "Order Confirmed", 
                    "Your order has been confirmed. We'll notify you once it's shipped.", "08 May, 09:15 AM", 
                    NotificationType.CONFIRMED, isUnread = true, hasThumbnails = true, orderId = "KK2505050664",
                    statusLabel = "Confirmed", extraThumbnails = 2)
            )
        }

        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = NotificationsAdapter(notifications) { item ->
            handleNotificationClick(item)
        }
    }

    private fun showOffersTab() {
        val notifications = listOf(
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Today"),
            NotificationItem("o1", "Special Offer Just for You!", 
                "Get 10% OFF up to ₹150 on your next order. Use code: KART10", "09:15 AM", 
                NotificationType.OFFER, isUnread = true, offerLabel1 = "10% OFF", offerLabel2 = "Up to ₹150"),
            NotificationItem("o2", "Free Delivery Offer", 
                "Shop for ₹599 or more & get FREE delivery on your order.", "08:45 AM", 
                NotificationType.FREE_DELIVERY_OFFER, isUnread = true, offerLabel1 = "FREE", offerLabel2 = "Delivery"),
            
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Yesterday"),
            NotificationItem("o3", "Weekend Super Sale!", 
                "Flat ₹100 OFF on orders above ₹999. Use code: WEEKEND100", "Yesterday, 06:30 PM", 
                NotificationType.WEEKEND_SALE, isUnread = true, offerLabel1 = "₹100 OFF", offerLabel2 = "on ₹999"),
            NotificationItem("o4", "Mega Savings on Garden Care", 
                "Up to 20% OFF on Garden Tools, Pots, Seeds & more.", "Yesterday, 11:20 AM", 
                NotificationType.GARDEN_SALE, isUnread = true, offerLabel1 = "UP TO", offerLabel2 = "20% OFF"),
            
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = "Earlier"),
            NotificationItem("o5", "Exclusive Member Offer", 
                "Enjoy extra 5% OFF on your next purchase. Use code: MEMBER5", "18 May, 07:45 PM", 
                NotificationType.MEMBER_OFFER, isUnread = true, offerLabel1 = "5% OFF", offerLabel2 = "Extra"),
            NotificationItem("o6", "Refer & Earn", 
                "Refer your friends & get ₹100 KrishiKart Cash on their first order.", "17 May, 05:10 PM", 
                NotificationType.REFER_EARN, isUnread = true, offerLabel1 = "EARN", offerLabel2 = "₹100")
        )

        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = NotificationsAdapter(notifications) { item ->
            // Handle offer click
        }
    }

    private fun showUpdatesTab() {
        val notifications = listOf(
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_today)),
            NotificationItem("u1", getString(R.string.notif_product_launch_title), 
                getString(R.string.notif_product_launch_msg), "10:15 AM", 
                NotificationType.PRODUCT_LAUNCH, isUnread = true, hasThumbnails = true),
            NotificationItem("u2", getString(R.string.notif_delivery_update_title), 
                getString(R.string.notif_delivery_update_msg), "09:20 AM", 
                NotificationType.DELIVERY_UPDATE, isUnread = true),
            NotificationItem("u3", getString(R.string.notif_app_update_title), 
                getString(R.string.notif_app_update_msg), "08:30 AM", 
                NotificationType.APP_UPDATE, isUnread = true),
            
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_yesterday)),
            NotificationItem("u4", getString(R.string.notif_festival_sale_title), 
                getString(R.string.notif_festival_sale_msg), "Yesterday, 07:45 PM", 
                NotificationType.FESTIVAL_SALE, isUnread = true),
            NotificationItem("u5", getString(R.string.notif_sustainability_title), 
                getString(R.string.notif_sustainability_msg), "Yesterday, 05:10 PM", 
                NotificationType.SUSTAINABILITY, isUnread = true),
            
            NotificationItem("", "", "", "", NotificationType.WELCOME, sectionHeader = getString(R.string.notif_earlier)),
            NotificationItem("u6", getString(R.string.notif_security_update_title), 
                getString(R.string.notif_security_update_msg), "18 May, 11:30 AM", 
                NotificationType.SECURITY, isUnread = true),
            NotificationItem("u7", getString(R.string.notif_thank_you_title), 
                getString(R.string.notif_thank_you_msg), "17 May, 09:00 AM", 
                NotificationType.THANK_YOU, isUnread = true)
        )

        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = NotificationsAdapter(notifications) { item ->
            // Handle update click
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}