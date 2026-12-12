package com.darhub.krishikart

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.darhub.krishikart.data.network.models.PaymentOrderData
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.ActivityMainBinding
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.PaymentState
import com.darhub.krishikart.ui.viewmodel.PaymentViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.razorpay.Checkout
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import org.json.JSONObject

// Razorpay Checkout reports its result to the Activity that opened it.
class MainActivity : AppCompatActivity(), PaymentResultWithDataListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var mainViewModel: MainViewModel
    private lateinit var paymentViewModel: PaymentViewModel
    private var paymentDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (navController.currentDestination?.id == item.itemId) {
                return@setOnItemSelectedListener true
            }
            
            val navOptions = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.homeFragment, item.itemId == R.id.homeFragment)
                .build()

            try {
                navController.navigate(item.itemId, null, navOptions)
                true
            } catch (e: Exception) {
                false
            }
        }

        // Keep bottom navigation menu item checked according to current destination
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val menu = binding.bottomNavigation.menu
            for (i in 0 until menu.size()) {
                val item = menu.getItem(i)
                if (item.itemId == destination.id) {
                    item.isChecked = true
                    break
                }
            }
        }

        observePayment(navController)
    }

    private fun observePayment(navController: NavController) {
        mainViewModel = ViewModelProvider(this, ViewModelFactory(MainRepository()))[MainViewModel::class.java]
        paymentViewModel = ViewModelProvider(this)[PaymentViewModel::class.java]

        paymentViewModel.state.observe(this) { state ->
            paymentDialog?.dismiss()
            paymentDialog = null
            when (state) {
                PaymentState.Starting -> showProgress("Opening payment…")
                PaymentState.Confirming -> showProgress("Confirming payment…")
                is PaymentState.Ready -> {
                    paymentViewModel.checkoutOpened()
                    openCheckout(state.data, state.method)
                }
                is PaymentState.Paid -> {
                    if (mainViewModel.markPaidByServer(state.orderId)) {
                        paymentViewModel.consume()
                        navController.navigate(R.id.orderSuccessFragment)
                    } else {
                        // recovered at app start: the order list is not loaded yet
                        showMessage("Payment received", "Order ${state.orderId} is paid.")
                    }
                }
                is PaymentState.Processing -> showMessage(
                    "Payment is processing",
                    "We will update order ${state.orderId} as soon as the bank confirms."
                )
                is PaymentState.NotPaid -> showMessage(
                    "Payment not completed",
                    state.message,
                    retry = { paymentViewModel.pay(state.orderId, state.method) }
                )
                PaymentState.Idle, PaymentState.CheckoutOpen -> Unit
            }
        }
        paymentViewModel.checkPendingPayment()
    }

    private fun showProgress(text: String) {
        paymentDialog = AlertDialog.Builder(this).setMessage(text).setCancelable(false).show()
    }

    private fun showMessage(title: String, message: String, retry: (() -> Unit)? = null) {
        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(false)
            .setNegativeButton("Close") { _, _ -> paymentViewModel.consume() }
        if (retry != null) {
            builder.setPositiveButton("Pay again") { _, _ ->
                paymentViewModel.consume()
                retry()
            }
        }
        paymentDialog = builder.show()
    }

    private fun openCheckout(data: PaymentOrderData, method: String?) {
        val prefill = JSONObject()
            .put("name", data.prefill?.name.orEmpty())
            .put("contact", data.prefill?.contact.orEmpty())
            .put("email", data.prefill?.email.orEmpty())
        if (method != null) prefill.put("method", method)

        val options = JSONObject()
            .put("name", "KrishiKart")
            .put("description", "Order ${data.orderId}")
            .put("order_id", data.razorpayOrderId)
            .put("amount", data.amount)
            .put("currency", data.currency)
            .put("prefill", prefill)

        try {
            val checkout = Checkout()
            checkout.setKeyID(data.keyId) // public key only; the secret stays on the server
            checkout.open(this, options)
        } catch (e: Exception) {
            paymentViewModel.onCheckoutError()
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, data: PaymentData?) {
        paymentViewModel.onCheckoutSuccess(razorpayPaymentId, data?.orderId, data?.signature)
    }

    override fun onPaymentError(code: Int, response: String?, data: PaymentData?) {
        paymentViewModel.onCheckoutError()
    }

    override fun onDestroy() {
        paymentDialog?.dismiss()
        super.onDestroy()
    }
}
