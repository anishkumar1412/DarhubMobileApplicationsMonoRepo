package com.darhub.darhubfarmer.data.repository

import com.darhub.darhubfarmer.R

/**
 * Single Source of Truth for the entire application.
 * Currently serves mock data for UI design. 
 * FUTURE: This is where you will connect Retrofit/API calls.
 */
object MainRepository {

    private var farmerOrders: List<Order> = emptyList()

    // --- User Session ---
    var currentFarmerFirstName: String = ""
    var currentFarmerLastName: String = ""
    var currentFarmerPhone: String = ""

    // --- User Stats ---
    fun getWalletBalance() = "₹2,450"
    fun getTotalAcres() = "35.6"
    fun getActiveCrops() = "4"
    fun getUpcomingCount() = "2"
    fun getCompletedCount() = "12"

    // --- Saved Farms ---
    val savedFarmsList = mutableListOf<SavedFarm>()

    // --- Payment Transactions ---
    fun getMockTransactions(): List<TransactionModel> {
        return listOf(
            TransactionModel("Rice Spraying Service", "Booking ID: BK250522001", R.drawable.ic_clipboard, "22 May 2026, 08:30 AM", "₹2,800", "Paid", "#4CAF50", R.drawable.ic_check_circle_green, R.drawable.img_drone_field_banner, false, "UPI", "Download Invoice", 0),
            TransactionModel("Wallet Top-up", "Transaction ID: TXN2505200456", R.drawable.ic_check_circle_green, "20 May 2026, 11:20 AM", "₹1,000", "Success", "#4CAF50", R.drawable.ic_check_circle_green, R.drawable.ic_wallet, true, "UPI", "Download Receipt", 0),
            TransactionModel("Cotton Spraying Service", "Booking ID: BK250524005", R.drawable.ic_clock, "24 May 2026, 09:30 AM", "₹1,500", "Payment Pending", "#FF9800", R.drawable.ic_clock, R.drawable.img_slider_6, false, "Net Banking", "Download Invoice", 40),
            TransactionModel("Refund - Service Cancelled", "Booking ID: BK250512002", R.drawable.ic_refresh, "13 May 2026, 04:30 PM", "+ ₹1,500", "Refunded", "#4CAF50", R.drawable.ic_check_circle_green, R.drawable.img_slider_1, false, "Credit Card", "Download Receipt", 0, "₹1,500", "14 May 2026", "12 May", "13 May", "14 May"),
            TransactionModel("Drone Service - Field Mapping", "Booking ID: BK250515001", R.drawable.ic_clipboard, "15 May 2026, 10:15 AM", "₹1,500", "Cancelled", "#D32F2F", R.drawable.ic_close, R.drawable.img_drone_field_banner, false, "", "", 0, "", "", "", "", "", "₹150", "₹1,350", "Weather Issue", "15 May 2026, 10:25 AM")
        )
    }

    fun getTransactionById(id: String): TransactionModel? {
        return getMockTransactions().find { it.idText.contains(id) }
    }

    // --- Orders ---
    fun getMockOrders(status: OrderStatus): List<Order> {
        val list = mutableListOf<Order>()
        
        if (status == OrderStatus.ALL) {
            OrderStatus.entries.forEach { s ->
                if (s != OrderStatus.ALL) {
                    list.addAll(getMockOrders(s))
                }
            }
            return list
        }
        
        when (status) {
            OrderStatus.UPCOMING -> {
                list.add(Order(id = "DRN-115-A", title = "Rice Spraying", date = "22 May 2026", time = "08:30 AM - 10:30 AM", location = "Field A • 12.5 Acres", pilotName = "Rajendra Das", droneName = "DJI Agras T30", totalAmount = "₹2,800", paymentStatus = "Paid", orderStatus = status))
                list.add(Order(id = "DRN-224-B", title = "Cotton Spraying", date = "23 May 2026", time = "11:00 AM - 01:00 PM", location = "Field B • 8 Acres", pilotName = "Mahesh Parmar", droneName = "DJI Agras T40", totalAmount = "₹4,100", paymentStatus = "Pending", orderStatus = status))
            }
            OrderStatus.ONGOING -> {
                list.add(Order(id = "DRN-115-A", title = "Rice Spraying", date = "22 May 2026", time = "08:30 AM - 10:30 AM", location = "Field A • 12.5 Acres", pilotName = "Rajendra Das", droneName = "DJI Agras T30", totalAmount = "₹2,800", paymentStatus = "Paid", orderStatus = status))
            }
            OrderStatus.COMPLETED -> {
                list.add(Order(id = "DRN-889-C", title = "Wheat Spraying", date = "25 May 2026", time = "06:15 AM - 08:00 AM", location = "Field C • 10 Acres", pilotName = "Ramesh Yadav", droneName = "DJI Agras T20", totalAmount = "₹1,500", paymentStatus = "Paid", orderStatus = status))
                list.add(Order(id = "DRN-112-D", title = "Corn Spraying", date = "18 May 2026", time = "09:00 AM - 11:00 AM", location = "Field D • 15 Acres", pilotName = "Suresh Singh", droneName = "DJI Agras T30", totalAmount = "₹5,200", paymentStatus = "Paid", orderStatus = status))
            }
            OrderStatus.CANCELLED -> {
                list.add(Order(id = "DRN-445-E", title = "Groundnut Spraying", date = "10 May 2026", time = "07:00 AM - 09:00 AM", location = "Field E • 4 Acres", pilotName = "N/A", droneName = "N/A", totalAmount = "₹1,200", paymentStatus = "Refunded", orderStatus = status))
            }
            OrderStatus.PENDING -> {
                list.add(Order(id = "DRN-990-F", title = "Sugarcane Spraying", date = "28 May 2026", time = "10:00 AM - 12:00 PM", location = "Field F • 20 Acres", pilotName = "To be assigned", droneName = "To be assigned", totalAmount = "₹7,000", paymentStatus = "Pending", orderStatus = status))
            }
            OrderStatus.ALL -> { /* Handled above */ }
        }
        return list
    }

    fun setFarmerOrders(orders: List<Order>) {
        farmerOrders = orders
    }

    fun getOrderById(id: String): Order? = farmerOrders.find { it.id == id }
}
