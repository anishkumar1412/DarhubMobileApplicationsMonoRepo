package com.darhub.darhubfarmer.ui.fragments.orders

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.darhubfarmer.data.network.models.toOrder
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.repository.OrderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Shared ViewModel acting as a communication bridge between OrdersFragment (Search/Filter controls)
 * and OrdersListFragment (The actual lists).
 */
class OrdersViewModel : ViewModel() {

    private val orderRepository = OrderRepository()

    private val _searchQuery = MutableLiveData("")
    val searchQuery: LiveData<String> = _searchQuery

    // 0 = Newest, 1 = Oldest, 2 = Price High to Low, 3 = Price Low to High
    private val _currentFilterIndex = MutableLiveData(0)
    val currentFilterIndex: LiveData<Int> = _currentFilterIndex

    private val _selectedTab = MutableLiveData(0)
    val selectedTab: LiveData<Int> = _selectedTab

    private val _ordersList = MutableLiveData<List<Order>?>()
    val ordersList: LiveData<List<Order>?> = _ordersList

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private var fetchJob: Job? = null

    /**
     * Loads the booking list. [silent] refreshes (used by polling) never show the spinner or an error:
     * a failed background refresh keeps the list on screen and is simply retried on the next poll.
     */
    fun fetchOrders(status: String? = null, silent: Boolean = false) {
        if (fetchJob?.isActive == true) return
        fetchJob = viewModelScope.launch { loadOrders(status, silent) }
    }

    /** @return true when the list was loaded. */
    private suspend fun loadOrders(status: String?, silent: Boolean): Boolean {
        if (!silent) {
            _isLoading.value = true
            _errorMessage.value = null
        }
        try {
            // Primary: Fetch from official GET /api/farmer/bookings (FARMER_BOOKINGS_API.md)
            val response = orderRepository.getFarmerBookings(status = status, page = 1, limit = 50)
            if (response.isSuccessful && response.body()?.success == true) {
                val mappedOrders = (response.body()?.data ?: emptyList()).map { it.toOrder() }
                // Skip identical data so an unchanged list does not redraw the screen
                if (mappedOrders != _ordersList.value) {
                    MainRepository.setFarmerOrders(mappedOrders)
                    _ordersList.value = mappedOrders
                }
                return true
            }
            if (!silent) _errorMessage.value = "Failed to load orders (${response.code()})"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!silent) _errorMessage.value = e.localizedMessage ?: "Network error occurred"
        } finally {
            if (!silent) _isLoading.value = false
        }
        return false
    }

    // --- Real-time updates by polling (only while the Orders screen is visible) ---

    private var pollJob: Job? = null
    private var lastVersion: String? = null

    /**
     * Starts polling. Call from the Orders screen's onStart and pair it with [stopPolling] in onStop, so nothing
     * runs while the farmer is on another screen or the app is in the background.
     *
     * Cost control: each poll is one tiny request ({version}); the full list is downloaded only when the version
     * changed. The interval backs off while nothing changes and after failures, and is jittered so devices do
     * not hit the server in lockstep.
     */
    fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            var unchangedStreak = 0
            var failures = 0
            while (isActive) {
                when (pollOnce()) {
                    PollResult.CHANGED -> { unchangedStreak = 0; failures = 0 }
                    PollResult.UNCHANGED -> { unchangedStreak++; failures = 0 }
                    PollResult.FAILED -> failures++
                }
                delay(withJitter(nextDelayMs(unchangedStreak, failures)))
            }
        }
    }

    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private enum class PollResult { CHANGED, UNCHANGED, FAILED }

    private suspend fun pollOnce(): PollResult {
        val version = try {
            val response = orderRepository.getBookingsSyncVersion()
            response.body()?.takeIf { response.isSuccessful && it.success }?.version
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return PollResult.FAILED

        val known = lastVersion
        if (version == known) return PollResult.UNCHANGED
        // First poll of the session: the list loaded by the screen is taken as current; only load if there is none
        if (known == null && (_ordersList.value != null || fetchJob?.isActive == true)) {
            lastVersion = version
            return PollResult.UNCHANGED
        }
        if (fetchJob?.isActive == true) return PollResult.UNCHANGED   // a load is already running; re-check next tick
        return if (loadOrders(status = null, silent = true)) {
            lastVersion = version
            PollResult.CHANGED
        } else PollResult.FAILED
    }

    private fun nextDelayMs(unchangedStreak: Int, failures: Int): Long = when {
        failures > 0 -> minOf(POLL_BASE_MS shl minOf(failures, 3), POLL_MAX_FAILURE_MS)   // 20s, 40s, 60s...
        unchangedStreak < 3 -> POLL_BASE_MS
        else -> minOf(POLL_BASE_MS + (unchangedStreak - 2) * 5_000L, POLL_MAX_IDLE_MS)    // 15s... up to 30s
    }

    private fun withJitter(ms: Long): Long = (ms * (0.8 + Random.nextDouble() * 0.4)).toLong()

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }

    private companion object {
        const val POLL_BASE_MS = 10_000L
        const val POLL_MAX_IDLE_MS = 30_000L
        const val POLL_MAX_FAILURE_MS = 60_000L
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterOption(index: Int) {
        _currentFilterIndex.value = index
    }

    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }
}
