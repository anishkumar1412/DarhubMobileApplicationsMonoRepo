package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel

class LanguageSuccessFragment : Fragment(R.layout.fragment_language_success) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderLanguageSuccess)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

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
            AppViewModel.LanguageModel("ml", R.string.lang_malayalam, R.string.lang_malayalam_sub, "அ")
        )
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack("lang_select", FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }

        view.findViewById<View>(R.id.btnContinue).setOnClickListener {
            parentFragmentManager.popBackStack("lang_select", FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }

        view.findViewById<View>(R.id.btnGoToProfile).setOnClickListener {
            parentFragmentManager.popBackStack("lang_select", FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
    }
}
