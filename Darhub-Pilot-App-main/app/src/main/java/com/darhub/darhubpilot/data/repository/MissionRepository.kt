package com.darhub.darhubpilot.data.repository

import com.darhub.darhubpilot.data.mapper.AssignmentMapper
import com.darhub.darhubpilot.data.mapper.WorkFormats
import com.darhub.darhubpilot.data.model.ActiveDailyLog
import com.darhub.darhubpilot.data.model.AvailableRequest
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.TimelineStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * What the screens read for the pilot's requests, orders and daily logs.
 *
 * Requests, orders and the home-screen numbers are the pilot's real bookings, loaded from the backend by
 * [PilotWork] and mapped to the screen models by [AssignmentMapper]; nothing here is mock data any more.
 * The inventory, stock and maintenance sections further down are still sample data (no backend for them yet).
 */
object MissionRepository {

    private val workRepo get() = PilotWork.repository

    private val workspaceDateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH)

    // =========================================================================
    // REGION: REQUESTS & ORDERS (live)
    // =========================================================================

    /** The pilot's answer to each booking: New / Accepted / Declined. */
    fun getAllRequests(): List<AvailableRequest> = workRepo.all().mapNotNull(AssignmentMapper::toRequest)

    fun getRequestById(requestId: String): AvailableRequest? =
        workRepo.get(requestId)?.let(AssignmentMapper::toRequest)

    /** Accepted work, by progress: Upcoming / Ongoing / Pending verification / Completed / Cancelled. */
    fun getAllOrders(): List<MissionOrder> = workRepo.all().mapNotNull(AssignmentMapper::toOrder)

    // =========================================================================
    // REGION: ON-SCREEN WORK PROGRESS
    // =========================================================================

    /**
     * Local progress of the day being worked (arrived -> flying -> flight done). The backend only knows
     * "day started" and "day ended", so these in-between steps live here until the log is submitted.
     */
    private val activeWorkspaces = mutableMapOf<String, ActiveDailyLog>()

    fun getWorkspaceForMission(missionId: String): ActiveDailyLog {
        return activeWorkspaces.getOrPut(missionId) {
            ActiveDailyLog(
                logDate = workspaceDateFormatter.format(Date()),
                currentTimelineStep = TimelineStep.NOT_STARTED,
                acresCoveredToday = 0.0,
                fertilizersAdded = mutableListOf(),
                cashCollectedToday = 0.0,
                fieldImageProofPath = null,
                isLocationShared = false
            )
        }
    }

    fun clearAllWorkspaces() {
        activeWorkspaces.clear()
    }

    /** Forget the on-screen progress of a mission once its day has been submitted. */
    fun clearWorkspace(missionId: String) {
        activeWorkspaces.remove(missionId)
    }

    /** A finished day, read from the saved booking (the label is "MMM dd, yyyy" as shown in the logs table). */
    fun getPastLog(missionId: String, dateLabel: String): ActiveDailyLog {
        val day = findDay(missionId, dateLabel)
        return if (day != null) AssignmentMapper.toDailyLog(day)
        else ActiveDailyLog(dateLabel, TimelineStep.LOG_SUBMITTED, 0.0, mutableListOf(), 0.0, null, false)
    }

    /** Clock events (start / end) the backend recorded for one day. */
    fun getDayTimeline(missionId: String, dateLabel: String): List<Pair<String, String>> =
        findDay(missionId, dateLabel)?.let(AssignmentMapper::timelineOf) ?: emptyList()

    private fun findDay(missionId: String, dateLabel: String) =
        workRepo.get(missionId)?.days?.firstOrNull { WorkFormats.monthDayYear(it.date) == dateLabel }

    // =========================================================================
    // REGION: DASHBOARD CALCULATORS
    // =========================================================================

    data class DashboardSummary(
        val completedCount: Int,
        val acreage: Double,
        val totalAmount: Double
    )

    private fun istDate(pattern: String): String =
        SimpleDateFormat(pattern, Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }.format(Date())

    /** Working days finished today (India date). */
    fun getTodaySummary(): DashboardSummary {
        val today = istDate("yyyy-MM-dd")
        val s = AssignmentMapper.summary(workRepo.all()) { it == today }
        return DashboardSummary(s.completedCount, s.acreage, s.totalAmount)
    }

    /** Working days finished this month (India date). */
    fun getThisMonthSummary(): DashboardSummary {
        val month = istDate("yyyy-MM")
        val s = AssignmentMapper.summary(workRepo.all()) { it.startsWith(month) }
        return DashboardSummary(s.completedCount, s.acreage, 0.0)
    }

    // =========================================================================
    // REGION: INVENTORY MANAGEMENT DATA
    // =========================================================================

    enum class StockStatus(val label: String) {
        IN_STOCK("In Stock"),
        LOW_STOCK("Low Stock"),
        OUT_OF_STOCK("Out of Stock"),
        IN_TRANSIT("In Transit")
    }

    data class InventoryItem(
        val itemId: String,
        val name: String,
        val sku: String,
        val quantity: Int,
        val status: StockStatus,
        val unitPrice: Double,
        val location: String,
        val inDroneCount: Int = 0,         // NEW: Added for Item Details Screen
        val lowStockThreshold: Int = 3     // NEW: Added for Alert Settings
    )

    data class InventorySummary(
        val totalItems: Int,
        val inStockCount: Int,
        val lowStockCount: Int,
        val outOfStockCount: Int,
        val totalInDroneCount: Int         // NEW: Added for Quick Overview Card
    )

    // Updated mock data with new counts matching the UI designs
    private val inventoryList = mutableListOf(
        InventoryItem("INV-001", "Tattu 22000mAh Battery (12S)", "#TATTU-12S-22000", 14, StockStatus.IN_STOCK, 7000.0, "Aisle 1, Rack A", 4, 5),
        InventoryItem("INV-002", "Jiyi K++ V2 Flight Controller", "#JY-KPPV2-FC", 17, StockStatus.LOW_STOCK, 22500.0, "Aisle 3, Rack C", 6, 3), // Target Item for our UI
        InventoryItem("INV-003", "2212 920KV Brushless Motor", "#MT-2212-920KV", 24, StockStatus.IN_STOCK, 900.0, "Aisle 2, Rack A", 8, 10),
        InventoryItem("INV-004", "VK V9-AG FC", "#VK-V9-AG", 5, StockStatus.IN_STOCK, 18000.0, "Aisle 1, Rack B", 2, 2),
        InventoryItem("INV-005", "1045 Propeller (Pair)", "#PR-1045-BLK", 30, StockStatus.IN_STOCK, 500.0, "Aisle 1, Rack B", 12, 10),
        InventoryItem("INV-006", "30A ESC", "#ESC-30A", 4, StockStatus.LOW_STOCK, 1200.0, "Aisle 2, Rack A", 0, 5),
        InventoryItem("INV-007", "4S 2200mAh LiPo Battery", "#BAT-4S-2200", 0, StockStatus.OUT_OF_STOCK, 1500.0, "Aisle 2, Rack D", 0, 5)
    )

    fun getAllInventory(): List<InventoryItem> = inventoryList

    fun getInventoryItemById(itemId: String): InventoryItem? = inventoryList.find { it.itemId == itemId }

    fun getLowStockAlerts(): List<InventoryItem> = inventoryList.filter { it.status == StockStatus.LOW_STOCK }

    /**
     * Calculates the exact counts needed for the summary cards and filter tabs.
     */
    fun getInventorySummary(): InventorySummary {
        return InventorySummary(
            totalItems = inventoryList.size,
            inStockCount = inventoryList.count { it.status == StockStatus.IN_STOCK },
            lowStockCount = inventoryList.count { it.status == StockStatus.LOW_STOCK },
            outOfStockCount = inventoryList.count { it.status == StockStatus.OUT_OF_STOCK },
            totalInDroneCount = inventoryList.sumOf { it.inDroneCount } // Sums up all active items in drones
        )
    }

    // =========================================================================
    // REGION: VALUE DASHBOARD ANALYTICS (NEW)
    // =========================================================================

    data class TrendPoint(val monthLabel: String, val valueAmount: Double)
    data class CategoryValue(val categoryName: String, val amount: Double, val percentage: Double, val colorHex: String)
    data class LocationValue(val locationName: String, val amount: Double, val percentage: Double)

    data class MetricWithTrend(
        val valueAmount: Double,
        val subtitle: String,
        val trendPercentage: Double,
        val isTrendPositive: Boolean,
        val isLowerBetter: Boolean = false
    )

    data class ValueDashboardData(
        val totalAsset: MetricWithTrend,
        val brokenAsset: MetricWithTrend,
        val orderStock: MetricWithTrend,
        val pendingOrdersValue: MetricWithTrend,
        val trends: List<TrendPoint>,
        val categories: List<CategoryValue>,
        val locations: List<LocationValue>,
        val topItems: List<InventoryItem>
    )

    fun getValueDashboardData(): ValueDashboardData {
        return ValueDashboardData(
            totalAsset = MetricWithTrend(345000.0, "Calculated from 42 items", 12.5, isTrendPositive = true),
            brokenAsset = MetricWithTrend(22500.0, "Based on 5 markedly damaged items", 4.3, isTrendPositive = false, isLowerBetter = true),
            orderStock = MetricWithTrend(115000.0, "From 3 pending orders (55 items)", 18.7, isTrendPositive = true),
            pendingOrdersValue = MetricWithTrend(75000.0, "From 3 pending orders", 0.0, isTrendPositive = true),

            trends = listOf(
                TrendPoint("Dec '24", 240000.0),
                TrendPoint("Jan '25", 265000.0),
                TrendPoint("Feb '25", 280000.0),
                TrendPoint("Mar '25", 310000.0),
                TrendPoint("Apr '25", 325000.0),
                TrendPoint("May '25", 345000.0)
            ),

            categories = listOf(
                CategoryValue("Batteries", 120000.0, 34.8, "#1976D2"),
                CategoryValue("Flight Controllers", 90000.0, 26.1, "#4CAF50"),
                CategoryValue("Motors", 75000.0, 21.7, "#FFA000"),
                CategoryValue("ESC", 30000.0, 8.7, "#7B1FA2"),
                CategoryValue("Others", 30000.0, 8.7, "#9E9E9E")
            ),

            locations = listOf(
                LocationValue("Aisle 1, Rack A", 125500.0, 36.4),
                LocationValue("Aisle 3, Rack C", 95000.0, 27.5),
                LocationValue("Aisle 2, Rack B", 65000.0, 18.8),
                LocationValue("Aisle 4, Rack D", 35000.0, 10.1),
                LocationValue("Other Locations", 24500.0, 7.1)
            ),

            // KEY UPDATE: Now sorts by price and grabs exactly 5 items
            topItems = inventoryList.sortedByDescending { it.unitPrice }.take(5)
        )
    }
    // =========================================================================
    // REGION: STOCK ORDERS & LOGISTICS (NEW)
    // =========================================================================

    enum class LogisticsStatus(val label: String) {
        IN_TRANSIT("In Transit"),
        OUT_FOR_DELIVERY("Out for Delivery"),
        UPCOMING("Upcoming"),
        DELIVERED("Delivered")
    }

    data class StockOrder(
        val orderId: String,
        val itemName: String,
        val sku: String,
        val vendor: String,
        val originLocation: String,
        val orderedDate: String,
        val estDeliveryDate: String,
        val deliverySubtext: String, // e.g., "(2 Days Left)" or "(Today)"
        val quantity: Int,
        val orderValue: Double,
        val status: LogisticsStatus,

        // Timeline tracking dates (null if not reached yet)
        val datePlaced: String?,
        val dateShipped: String?,
        val dateTransitOrOut: String?, // Used for the 3rd dot
        val dateDelivered: String?
    )

    data class StockOrderSummary(
        val totalOrders: Int,
        val totalItems: Int,
        val totalValue: Double,
        val avgDeliveryDays: Double,
        val inTransitCount: Int,
        val outForDeliveryCount: Int,
        val upcomingCount: Int
    )

    // The mock data matching your screenshot perfectly
    private val stockOrdersList = mutableListOf(
        StockOrder(
            orderId = "PO-20250515-001",
            itemName = "Jiyi K++ V2 Flight Controller",
            sku = "#JY-KPPV2-FC",
            vendor = "Sky FC Pro Supply",
            originLocation = "From: Bengaluru, Karnataka",
            orderedDate = "May 15, 2025",
            estDeliveryDate = "May 20, 2025",
            deliverySubtext = "(2 Days Left)",
            quantity = 14,
            orderValue = 95000.0,
            status = LogisticsStatus.IN_TRANSIT,
            datePlaced = "May 15",
            dateShipped = "May 16",
            dateTransitOrOut = "May 16",
            dateDelivered = "Pending"
        ),
        StockOrder(
            orderId = "PO-20250514-002",
            itemName = "Tattu 22000mAh Battery (12S)",
            sku = "#TATTU-12S-22000",
            vendor = "Battery World",
            originLocation = "From: Delhi",
            orderedDate = "May 14, 2025",
            estDeliveryDate = "May 21, 2025",
            deliverySubtext = "(1 Day Left)",
            quantity = 10,
            orderValue = 45000.0,
            status = LogisticsStatus.OUT_FOR_DELIVERY,
            datePlaced = "May 14",
            dateShipped = "May 17",
            dateTransitOrOut = "May 20",
            dateDelivered = "Pending"
        ),
        StockOrder(
            orderId = "PO-20250513-003",
            itemName = "Hobbywing X9 Motor (4-Pack)",
            sku = "#HW-X9-MTR",
            vendor = "RotorNation",
            originLocation = "From: Mumbai, Maharashtra",
            orderedDate = "May 13, 2025",
            estDeliveryDate = "May 18, 2025",
            deliverySubtext = "(Today)",
            quantity = 6,
            orderValue = 54000.0,
            status = LogisticsStatus.IN_TRANSIT,
            datePlaced = "May 13",
            dateShipped = "May 18",
            dateTransitOrOut = "May 16",
            dateDelivered = "Pending"
        ),
        StockOrder(
            orderId = "PO-20250516-004",
            itemName = "VK V9-AG FC",
            sku = "#VK-V9-AG",
            vendor = "Vendor Pending",
            originLocation = "From: Unknown",
            orderedDate = "May 16, 2025",
            estDeliveryDate = "May 22, 2025",
            deliverySubtext = "(4 Days Left)",
            quantity = 8,
            orderValue = 28400.0,
            status = LogisticsStatus.UPCOMING,
            datePlaced = "May 16",
            dateShipped = "Pending",
            dateTransitOrOut = "Pending",
            dateDelivered = "Pending"
        )
    )

    fun getAllStockOrders(): List<StockOrder> = stockOrdersList

    fun getStockOrderSummary(): StockOrderSummary {
        // Simulating the 8 total orders, 128 items, etc., from the screenshot
        return StockOrderSummary(
            totalOrders = 8,
            totalItems = 128,
            totalValue = 125400.0,
            avgDeliveryDays = 3.2,
            inTransitCount = 5,
            outForDeliveryCount = 2,
            upcomingCount = 1
        )
    }

    // =========================================================================
    // REGION: DRONE MAINTENANCE DATA (NEW)
    // =========================================================================

    enum class DroneStatus(val label: String, val colorHex: String, val bgHex: String) {
        ACTIVE("Active", "#2E7D32", "#E8F5E9"), // Green
        INACTIVE("Inactive", "#D32F2F", "#FFEBEE"), // Red
        MAINTENANCE("In Maintenance", "#F57C00", "#FFF3E0") // Orange
    }

    enum class TaskStatus(val label: String, val colorHex: String, val bgHex: String) {
        UPCOMING("Upcoming", "#1976D2", "#E3F2FD"), // Blue
        PENDING("Pending", "#F57C00", "#FFF3E0"),   // Orange
        SCHEDULED("Scheduled", "#7B1FA2", "#F3E5F5"), // Purple
        COMPLETED("Completed", "#2E7D32", "#E8F5E9"), // Green
        OVERDUE("Overdue", "#D32F2F", "#FFEBEE")      // Red
    }

    // Top Profile Card Data
    data class DroneProfile(
        val modelName: String,
        val status: DroneStatus,
        val droneId: String,
        val totalFlightTime: String,
        val totalFlights: Int,
        val healthScore: Int
    )

    // Sub-system health for the progress bars
    data class SystemHealth(val systemName: String, val healthPercentage: Int)

    // The 4 Summary Metric Cards
    data class MaintenanceSummaryMetrics(
        val overallHealthStatus: String,
        val overallHealthScore: Int,
        val nextMaintenanceDate: String,
        val flightTimeLeft: String,
        val activeAlerts: Int
    )

    // Individual Task for the Bottom List
    data class MaintenanceTask(
        val taskId: String,
        val title: String,
        val description: String,
        val dueDate: String,
        val daysLeftText: String,
        val status: TaskStatus
    )

    // The master wrapper containing everything for the screen
    data class DroneMaintenanceData(
        val profile: DroneProfile,
        val metrics: MaintenanceSummaryMetrics,
        val systemHealthList: List<SystemHealth>,
        val scheduleChecklist: List<String>,
        val maintenanceTasks: List<MaintenanceTask>
    )

    fun getDroneMaintenanceData(): DroneMaintenanceData {
        return DroneMaintenanceData(
            profile = DroneProfile(
                modelName = "DJI Agras T30",
                status = DroneStatus.ACTIVE,
                droneId = "DRN-217-A",
                totalFlightTime = "142 hrs 30 mins",
                totalFlights = 86,
                healthScore = 82
            ),
            metrics = MaintenanceSummaryMetrics(
                overallHealthStatus = "Good",
                overallHealthScore = 82,
                nextMaintenanceDate = "20 May 2025",
                flightTimeLeft = "18 hrs 45 mins",
                activeAlerts = 2
            ),
            systemHealthList = listOf(
                SystemHealth("Airframe", 85),
                SystemHealth("Propulsion System", 80),
                SystemHealth("Spray System", 75),
                SystemHealth("Battery System", 88),
                SystemHealth("Electronics", 92)
            ),
            scheduleChecklist = listOf(
                "Routine Inspection",
                "Propeller Check",
                "Spray System Cleaning",
                "Firmware Check",
                "Battery Health Check"
            ),
            maintenanceTasks = listOf(
                // UPCOMING / SCHEDULED
                MaintenanceTask("T-001", "Routine Inspection", "Full drone inspection and system check", "20 May 2025", "In 12 Days", TaskStatus.UPCOMING),
                MaintenanceTask("T-002", "Propeller Check & Replacement", "Check propellers for wear and balance", "20 May 2025", "In 12 Days", TaskStatus.UPCOMING),
                MaintenanceTask("T-003", "Spray System Cleaning", "Clean tanks, nozzles and filters", "20 May 2025", "In 12 Days", TaskStatus.PENDING),
                MaintenanceTask("T-004", "Firmware & Calibration", "Check firmware and calibrate sensors", "28 May 2025", "In 20 Days", TaskStatus.SCHEDULED),
                MaintenanceTask("T-005", "Battery Health Check", "Full battery performance test", "28 May 2025", "In 20 Days", TaskStatus.SCHEDULED),

                // OVERDUE
                MaintenanceTask("T-006", "Motor Bearing Lubrication", "Lubricate all 4 motor bearings", "05 May 2025", "15 Days Overdue", TaskStatus.OVERDUE),
                MaintenanceTask("T-007", "Pump Flow Calibration", "Calibrate agricultural spray pump", "02 May 2025", "18 Days Overdue", TaskStatus.OVERDUE),

                // COMPLETED
                MaintenanceTask("T-008", "Landing Gear Inspection", "Check carbon fiber tubes for cracks", "15 Apr 2025", "Done", TaskStatus.COMPLETED),
                MaintenanceTask("T-009", "Telemetry Module Update", "Flash latest telemetry firmware", "10 Apr 2025", "Done", TaskStatus.COMPLETED)
            )
        )
    }

    // =========================================================================
    // REGION: MAINTENANCE TASK FORM DATA (NEW)
    // =========================================================================

    // Represents a single row in the Maintenance Checklist table
    data class ChecklistItem(
        val componentName: String,
        val componentSubtext: String,
        val iconResName: String, // We'll map this in the adapter
        val expectedStatus: String,
        var actualStatus: String,
        var remarks: String
    )

    // The data backing the entire form screen
    data class TaskFormData(
        val profile: DroneProfile, // Reusing the profile from the previous screen
        val maintenanceTypes: List<String>,
        val taskNames: List<String>,
        val scheduledDate: String,
        val actualDate: String,
        val engineers: List<String>,
        val checklist: List<ChecklistItem>,
        val engineerNotes: String,
        val nextRecommendedDate: String,
        val estFlightHours: String,
        val policyNote: String
    )

    fun getTaskFormData(): TaskFormData {
        return TaskFormData(
            profile = getDroneMaintenanceData().profile, // Using exact same top profile
            maintenanceTypes = listOf("Scheduled Maintenance", "Emergency Repair", "Routine Check"),
            taskNames = listOf("Routine Inspection", "Propeller Replacement", "Motor Swap"),
            scheduledDate = "20 May 2026",
            actualDate = "20 May 2026",
            engineers = listOf("Mahesh Parmar", "Rahul Desai", "Amit Singh"),
            checklist = listOf(
                ChecklistItem("Airframe & Structure", "Check frame, arms, landing gear", "ic_structure", "Good", "Good", "No cracks or damage found"),
                ChecklistItem("Propulsion System", "Motors, ESCs, wires", "ic_motor", "Good", "Good", "All motors working normal"),
                ChecklistItem("Propellers", "Check for wear, cracks, balance", "ic_propeller", "Good", "Wear & Tear", "Minor wear on prop tips"),
                ChecklistItem("Spray System", "Tanks, nozzles, pump, pipes", "ic_spray", "Good", "Good", "Nozzles clean, flow normal"),
                ChecklistItem("Battery Health", "Voltage, cycles, performance", "ic_battery", "Good", "Good", "Battery health 92%"),
                ChecklistItem("Electronics & Sensors", "GPS, IMU, Radar, FPV", "ic_sensor", "Good", "Good", "All sensors calibrated"),
                ChecklistItem("Firmware & Calibration", "Check firmware & calibrate", "ic_firmware", "Updated", "Updated", "Firmware v01.02.0600"),
                ChecklistItem("General Condition", "Overall cleanliness & appearance", "ic_general", "Good", "Good", "Drone is clean and ready")
            ),
            engineerNotes = "Routine inspection completed. Drone is in good condition. Minor propeller wear noticed. No further action required.",
            nextRecommendedDate = "10 Jan 2026",
            estFlightHours = "+20 Flight Hours",
            policyNote = "Based on usage and manufacturer guidelines"
        )
    }

    // =========================================================================
    // REGION: ADD STOCK FORM DATA (NEW)
    // =========================================================================

    data class AddStockReferenceData(
        val sources: List<String>,
        val vendors: List<String>,
        val storageLocations: List<String>
    )

    fun getAddStockReferenceData(): AddStockReferenceData {
        return AddStockReferenceData(
            sources = listOf("Purchase Order", "Transfer In", "Return/Refund", "Found Inventory"),
            vendors = listOf("Sky FC Pro Supply", "Battery World", "RotorNation", "DJI Official"),
            storageLocations = listOf(
                "Aisle 3, Rack C (Main Storage)",
                "Aisle 1, Rack A (Battery Safe)",
                "Aisle 2, Rack B",
                "Receiving Bay"
            )
        )
    }

    // =========================================================================
    // REGION: REMOVE STOCK FORM DATA (NEW)
    // =========================================================================

    data class RemoveStockReferenceData(
        val associatedOrders: List<String>,
        val removalReasons: List<String>
    )

    fun getRemoveStockReferenceData(): RemoveStockReferenceData {
        return RemoveStockReferenceData(
            associatedOrders = listOf(
                "Req No: #882103441",
                "Req No: #882103442",
                "Internal Maintenance",
                "General Damage"
            ),
            removalReasons = listOf(
                "Broken",
                "Lost in Transit",
                "Consumed in Mission",
                "Defective/Warranty"
            )
        )
    }

    // =========================================================================
    // REGION: STOCK USAGE HISTORY (NEW)
    // =========================================================================

    enum class TransactionType {
        DEDUCTION_DAMAGE, DEDUCTION_TESTING, DEDUCTION_MISSING, ADDITION_REORDER, ADDITION_INITIAL
    }

    data class StockTransaction(
        val id: String,
        val title: String,
        val type: TransactionType,
        val quantityChange: Int, // e.g., -1 or +10
        val referenceNo: String,
        val reason: String,
        val user: String,
        val date: String,
        val time: String
    )

    fun getStockHistory(): List<StockTransaction> {
        return listOf(
            StockTransaction("TX-001", "Stock Adjustment (Damage)", TransactionType.DEDUCTION_DAMAGE, -1, "Req No: #882103441", "Damage (Unit 2 broken during pre-flight test.)", "R. Das", "May 15, 2025", "12:49 PM"),
            StockTransaction("TX-002", "Stock Adjustment (Damage)", TransactionType.DEDUCTION_DAMAGE, -2, "Req No: #879101234", "Fulfillment (Damaged during packing)", "P. Shah", "May 15, 2025", "11:15 AM"),
            StockTransaction("TX-003", "Stock Adjustment (Testing)", TransactionType.DEDUCTION_TESTING, -1, "Req No: #869709076", "Testing (Calibration failure)", "A. Singh", "May 14, 2025", "09:30 AM"),
            StockTransaction("TX-004", "Stock Adjustment (Damage)", TransactionType.DEDUCTION_DAMAGE, -3, "Req No: #863304567", "Damage (Water damage in storage)", "R. Das", "May 13, 2025", "04:25 PM"),
            StockTransaction("TX-005", "Stock Adjustment (Missing)", TransactionType.DEDUCTION_MISSING, -1, "Req No: #851102345", "Missing (Not found in aisle 3)", "R. Das", "May 12, 2025", "02:10 PM"),
            StockTransaction("TX-006", "Stock Reorder Received", TransactionType.ADDITION_REORDER, 10, "Order No: PO-20250510-001", "Vendor: Sky FC Pro Supply", "System", "May 10, 2025", "10:20 AM"),
            StockTransaction("TX-007", "Initial Stock Added", TransactionType.ADDITION_INITIAL, 20, "Reference: Opening Stock", "-", "System", "May 1, 2025", "09:00 AM")
        )
    }

    // =========================================================================
    // REGION: ADD NEW ACCESSORY FORM DATA
    // =========================================================================

    data class AccessoryReferenceData(
        val categories: List<String>,
        val units: List<String>,
        val taxRates: List<String>
    )

    fun getAccessoryReferenceData(): AccessoryReferenceData {
        return AccessoryReferenceData(
            categories = listOf("Flight Controller", "Propellers", "Batteries", "Motors", "Sensors", "Frames"),
            units = listOf("Pieces (pcs)", "Box", "Set", "Pair", "Meters"),
            taxRates = listOf("Exempt (0%)", "GST @ 5%", "GST @ 12%", "GST @ 18%", "GST @ 28%")
        )
    }

    // =========================================================================
    // REGION: ACCESSORY DETAILS VIEW (DYNAMIC LIST)
    // =========================================================================

    data class AccessoryDetails(
        val id: String,
        val name: String,
        val sku: String,
        val category: String,
        val brand: String,
        val stockQuantity: Int,
        val reorderLevel: Int,
        val purchasePrice: Double,
        val salesPrice: Double,
        val mrp: Double,
        val taxRate: String,
        val hsnCode: String,
        val unit: String,
        val openingStock: Int,
        val status: String,
        val createdOn: String,
        val lastUpdated: String,
        val description: String,
        val weight: String,
        val dimensions: String,
        val warranty: String,
        val reservedStock: Int,
        val availableStock: Int
    )

    // A mutable list acts as our temporary database while the app is running
    private val accessoryDetailsDatabase = mutableListOf(
        AccessoryDetails(
            id = "INV-002",
            name = "DJI Mini 4 Pro Drone",
            sku = "DRN-MINI-4PRO",
            category = "Drones",
            brand = "DJI",
            stockQuantity = 10,
            reorderLevel = 2,
            purchasePrice = 62000.00,
            salesPrice = 69999.00,
            mrp = 74999.00,
            taxRate = "18% (GST)",
            hsnCode = "88062200",
            unit = "Nos",
            openingStock = 10,
            status = "In Stock",
            createdOn = "25 May 2026, 02:30 PM",
            lastUpdated = "25 May 2026, 02:30 PM",
            description = "DJI Mini 4 Pro Drone with 4K Camera, GPS & Obstacle Avoidance.",
            weight = "249 g",
            dimensions = "298 x 373 x 101 mm\n(Folded)",
            warranty = "12 Months",
            reservedStock = 0,
            availableStock = 10
        )
    )

    fun getAccessoryDetails(id: String): AccessoryDetails? {
        return accessoryDetailsDatabase.find { it.id == id }
    }

    /**
     * Saves a newly created accessory and returns its unique generated ID.
     */
    fun saveNewAccessory(item: AccessoryDetails): String {
        val newId = "INV-NEW-${System.currentTimeMillis()}"
        val newItem = item.copy(id = newId)
        accessoryDetailsDatabase.add(0, newItem) // Add to the top of our in-memory list
        return newId
    }

    // =========================================================================
    // REGION: UPCOMING MAINTENANCE TIMELINE
    // =========================================================================

    data class UpcomingTask(
        val day: String,
        val month: String,
        val year: String,
        val title: String,
        val subtitle: String,
        val daysLeft: String,
        val dotColorHex: String
    )

    fun getUpcomingMaintenanceTasks(): List<UpcomingTask> {
        return listOf(
            UpcomingTask("20", "MAY", "2025", "Routine Inspection", "Full drone inspection and system check", "In 12 Days", "#1976D2"), // Blue
            UpcomingTask("20", "MAY", "2025", "Propeller Check & Replacement", "Check propellers for wear and balance", "In 12 Days", "#7B1FA2"), // Purple
            UpcomingTask("20", "MAY", "2025", "Spray System Cleaning", "Clean tanks, nozzles and filters", "In 12 Days", "#F57C00"), // Orange
            UpcomingTask("28", "MAY", "2025", "Firmware & Calibration", "Check firmware and calibrate sensors", "In 20 Days", "#1A2340"), // Dark Blue
            UpcomingTask("28", "MAY", "2025", "Battery Health Check", "Full battery performance test", "In 20 Days", "#4CAF50")  // Green
        )
    }

    // =========================================================================
    // REGION: PARTS & COMPONENTS DATA
    // =========================================================================

    data class PartComponent(
        val id: String,
        val name: String,
        val partNumber: String,
        val category: String,
        val conditionPct: Int,
        val usage: String,
        val status: String
    )

    fun getDroneParts(): List<PartComponent> {
        return listOf(
            PartComponent("1", "Propeller (CW)", "12345678", "Propulsion", 95, "42 / 50\nFlights", "Good"),
            PartComponent("2", "Propeller (CCW)", "12345679", "Propulsion", 90, "42 / 50\nFlights", "Good"),
            PartComponent("3", "Spray Nozzle", "23456780", "Spray System", 75, "120 / 150\nHours", "Needs Attention"),
            PartComponent("4", "Pump", "23456781", "Spray System", 88, "180 / 200\nHours", "Good"),
            PartComponent("5", "Battery", "34567890", "Power System", 60, "120 / 200\nCycles", "Needs Attention"),
            PartComponent("6", "Battery Charger", "34567891", "Power System", 92, "-", "Good"),
            PartComponent("7", "Radar Module", "45678901", "Electronics", 85, "-", "Good"),
            PartComponent("8", "Flight Controller", "45678902", "Electronics", 98, "-", "Good")
        )
    }

    // =========================================================================
    // REGION: MAINTENANCE HISTORY DATA
    // =========================================================================

    data class MaintenanceHistoryRecord(
        val id: String,
        val date: String,
        val time: String,
        val taskTitle: String,
        val taskDesc: String,
        val technicianName: String,
        val technicianRole: String,
        val flightHours: String,
        val status: String
    )

    fun getMaintenanceHistoryRecords(): List<MaintenanceHistoryRecord> {
        return listOf(
            MaintenanceHistoryRecord("H1", "18 May 2026", "10:30 AM", "Routine Inspection", "Full drone inspection and system check", "Rahul Sharma", "Technician", "142 hrs 30 mins", "Completed"),
            MaintenanceHistoryRecord("H2", "10 May 2026", "02:15 PM", "Propeller Check & Replacement", "Check propellers for wear and balance", "Rahul Sharma", "Technician", "141 hrs 45 mins", "Completed"),
            MaintenanceHistoryRecord("H3", "04 May 2026", "11:45 AM", "Spray System Cleaning", "Clean tanks, nozzles and filters", "Amit Verma", "Technician", "140 hrs 20 mins", "Completed"),
            MaintenanceHistoryRecord("H4", "28 Apr 2026", "05:00 PM", "Firmware & Calibration", "Check firmware and calibrate sensors", "Amit Verma", "Technician", "138 hrs 10 mins", "Completed"),
            MaintenanceHistoryRecord("H5", "20 Apr 2026", "09:10 AM", "Battery Health Check", "Full battery performance test", "Rahul Sharma", "Technician", "136 hrs 15 mins", "Completed"),
            MaintenanceHistoryRecord("H6", "15 Apr 2026", "03:30 PM", "Nozzle Replacement", "Replace worn out spray nozzles", "Vikram Singh", "Technician", "134 hrs 40 mins", "Completed"),
            MaintenanceHistoryRecord("H7", "02 Apr 2026", "04:00 PM", "General Cleaning", "Body and component cleaning", "Vikram Singh", "Technician", "132 hrs 10 mins", "Completed"),
            MaintenanceHistoryRecord("H8", "25 Mar 2026", "11:30 AM", "Pre-Season Inspection", "Complete pre-season system check", "Rahul Sharma", "Technician", "130 hrs 00 mins", "Completed")
        )
    }

    // =========================================================================
    // REGION: ALERTS DATA
    // =========================================================================

    enum class AlertPriority {
        HIGH, MEDIUM, RESOLVED
    }

    data class DroneAlert(
        val id: String,
        val title: String,
        val description: String,
        val priority: AlertPriority,
        val dateText: String, // E.g., "18 May 2026, 09:10 AM"
        val component: String,
        val flightHours: String,
        val statusText: String,
        val resolvedBy: String? = null // Only used if priority is RESOLVED
    )

    fun getDroneAlerts(): List<DroneAlert> {
        return listOf(
            DroneAlert(
                id = "A1",
                title = "Battery Health Check",
                description = "Battery performance is below recommended threshold.",
                priority = AlertPriority.HIGH,
                dateText = "18 May 2026, 09:10 AM",
                component = "Battery",
                flightHours = "138 hrs 0 mins",
                statusText = "Needs Attention"
            ),
            DroneAlert(
                id = "A2",
                title = "Spray Nozzle Wear",
                description = "Some spray nozzles are showing signs of wear.",
                priority = AlertPriority.MEDIUM,
                dateText = "10 May 2026, 08:45 AM",
                component = "Spray System",
                flightHours = "137 hrs 30 mins",
                statusText = "Needs Attention"
            ),
            DroneAlert(
                id = "A3",
                title = "Firmware Update Available",
                description = "New firmware update was available.",
                priority = AlertPriority.RESOLVED,
                dateText = "16 May 2026, 03:30 PM",
                component = "Flight Controller",
                flightHours = "-",
                statusText = "Resolved",
                resolvedBy = "Rahul Sharma"
            )
        )
    }
}