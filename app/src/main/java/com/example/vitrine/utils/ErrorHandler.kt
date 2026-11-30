package com.example.vitrine.utils

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.vitrine.ui.auth.LoginActivity

// Error Handling Reference Table from the API guide (section 6)
fun showApiError(activity: Activity, code: Int, errorBody: String?) {
    val error = errorBody ?: ""

    if (code == 401) {
        // JWT expired or invalid token -> go to Login
        Toast.makeText(activity, "Session expired, please login again.", Toast.LENGTH_SHORT).show()
        SessionManager(activity).clearSession()
        activity.startActivity(Intent(activity, LoginActivity::class.java))
        activity.finish()
    } else if (code == 400 && error.contains("CART_EMPTY")) {
        showAlert(activity, "Your cart is empty. Add items before placing an order.")
    } else if (code == 400 && error.contains("PRODUCT_UNAVAILABLE")) {
        showAlert(activity, "One or more items in your cart is out of stock.")
    } else if (code == 403) {
        showAlert(activity, "You do not have permission to perform this action.")
    } else {
        Toast.makeText(activity, "Server error: $code", Toast.LENGTH_SHORT).show()
    }
}

fun showAlert(activity: Activity, message: String) {
    AlertDialog.Builder(activity)
        .setTitle("Error")
        .setMessage(message)
        .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
        .show()
}
