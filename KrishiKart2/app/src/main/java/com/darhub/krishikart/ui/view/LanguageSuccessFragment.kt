package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.AppViewModel

class LanguageSuccessFragment : Fragment(R.layout.fragment_language_success) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        setupDetails(view)
        setupClickListeners(view)
    }

    private fun setupDetails(view: View) {
        val code = appViewModel.selectedLanguageCode.value ?: "en"
        val lang = getLanguages().find { it.code == code } ?: return

        view.findViewById<TextView>(R.id.tvNativeChar).text = lang.nativeChar
        view.findViewById<TextView>(R.id.tvLangName).setText(lang.nameRes)
        view.findViewById<TextView>(R.id.tvLangSubName).setText(lang.subNameRes)
    }

    private fun getLanguages(): List<AppViewModel.LanguageModel> {
        return listOf(
            AppViewModel.LanguageModel("en", R.string.lang_english, R.string.lang_english_sub, "A"),
            AppViewModel.LanguageModel("hi", R.string.lang_hindi, R.string.lang_hindi_sub, "अ"),
            AppViewModel.LanguageModel("gu", R.string.lang_gujarati, R.string.lang_gujarati_sub, "અ"),
            AppViewModel.LanguageModel("mr", R.string.lang_marathi, R.string.lang_marathi_sub, "म"),
            AppViewModel.LanguageModel("pa", R.string.lang_punjabi, R.string.lang_punjabi_sub, "ਪ"),
            AppViewModel.LanguageModel("ta", R.string.lang_tamil, R.string.lang_tamil_sub, "அ"),
            AppViewModel.LanguageModel("te", R.string.lang_telugu, R.string.lang_telugu_sub, "అ"),
            AppViewModel.LanguageModel("kn", R.string.lang_kannada, R.string.lang_kannada_sub, "ಕ"),
            AppViewModel.LanguageModel("bn", R.string.lang_bengali, R.string.lang_bengali_sub, "ব"),
            AppViewModel.LanguageModel("ml", R.string.lang_malayalam, R.string.lang_malayalam_sub, "അ")
        )
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            popToProfile()
        }

        view.findViewById<View>(R.id.btnContinue).setOnClickListener {
            popToProfile()
        }

        view.findViewById<View>(R.id.btnGoToProfile).setOnClickListener {
            popToProfile()
        }
    }

    private fun popToProfile() {
        findNavController().popBackStack(R.id.accountFragment, false)
    }
}
