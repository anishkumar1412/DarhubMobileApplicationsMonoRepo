package com.darhub.darhubfarmer.utils

import android.os.Build
import android.os.Bundle
import java.io.Serializable

@Suppress("DEPRECATION")
inline fun <reified T : Serializable> Bundle.getSerializableCompat(key: String): T? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getSerializable(key, T::class.java)
    } else {
        getSerializable(key) as? T
    }
}

/** Turns an exposed-dropdown field into a plain text field: free typing, no menu arrow. */
fun android.widget.AutoCompleteTextView.makeFreeText() {
    inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS
    setAdapter(null)
    var p = parent
    while (p != null && p !is com.google.android.material.textfield.TextInputLayout) p = p.parent
    (p as? com.google.android.material.textfield.TextInputLayout)?.endIconMode =
        com.google.android.material.textfield.TextInputLayout.END_ICON_NONE
}

/** Location fields must be chosen from the list, otherwise there is no id to send to the server. */
fun android.widget.AutoCompleteTextView.makePickOnly() {
    inputType = android.text.InputType.TYPE_NULL
}
