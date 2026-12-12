package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import android.widget.ImageView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel

class LanguageSelectionFragment : Fragment(R.layout.fragment_language_selection) {

    private lateinit var appViewModel: AppViewModel
    private var selectedLangCode: String = "en"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        selectedLangCode = appViewModel.selectedLanguageCode.value ?: "en"

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderLanguage)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val rvLanguages = view.findViewById<RecyclerView>(R.id.rvLanguages)
        val languages = getLanguages()
        val adapter = LanguageAdapter(languages)
        rvLanguages.adapter = adapter

        view.findViewById<View>(R.id.btnSaveLanguage).setOnClickListener {
            appViewModel.updateLanguage(selectedLangCode)
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                LanguageSuccessFragment()
            )
        }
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

    inner class LanguageAdapter(private val list: List<AppViewModel.LanguageModel>) :
        RecyclerView.Adapter<LanguageAdapter.LangViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LangViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_language_selection, parent, false)
            return LangViewHolder(v)
        }

        override fun onBindViewHolder(holder: LangViewHolder, position: Int) {
            val item = list[position]
            holder.tvNative.text = item.nativeChar
            holder.tvName.setText(item.nameRes)
            holder.tvSubName.setText(item.subNameRes)
            holder.rb.isChecked = item.code == selectedLangCode

            holder.itemView.setOnClickListener {
                val oldIndex = list.indexOfFirst { it.code == selectedLangCode }
                selectedLangCode = item.code
                notifyItemChanged(oldIndex)
                notifyItemChanged(position)
            }
        }

        override fun getItemCount() = list.size

        inner class LangViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvNative: TextView = v.findViewById(R.id.tvNativeChar)
            val tvName: TextView = v.findViewById(R.id.tvLangName)
            val tvSubName: TextView = v.findViewById(R.id.tvLangSubName)
            val rb: RadioButton = v.findViewById(R.id.rbLanguage)
        }
    }
}
