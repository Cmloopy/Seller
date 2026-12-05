package com.pro.naylaibaonhieu.settings

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.backup.BackupActivity
import com.pro.naylaibaonhieu.common.AppViewModelFactory
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.common.LocaleHelper
import com.pro.naylaibaonhieu.data.repository.LocalStats
import com.pro.naylaibaonhieu.databinding.ActivitySettingsBinding
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private var latestStats: LocalStats = LocalStats(0, 0, 0, 0)

    private val viewModel: SettingsViewModel by viewModels {
        AppViewModelFactory(application as NayLaiApplication)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.settingsRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.scrollSettings
        )

        binding.toolbar.setNavigationOnClickListener { finish() }

        renderLanguageLabel()
        renderVersionInfo()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshLocalStats()
        renderLanguageLabel()
    }

    private fun renderLanguageLabel() {
        val current = LocaleHelper.getCurrentLanguage(this)
        binding.tvCurrentLanguage.text = if (current == LocaleHelper.LANG_EN) {
            getString(R.string.settings_language_en)
        } else {
            getString(R.string.settings_language_vi)
        }
    }

    private fun renderVersionInfo() {
        val versionText = runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            val versionName = info.versionName ?: "1.0"
            val versionCode = PackageInfoCompat.getLongVersionCode(info)
            getString(R.string.settings_version_format, versionName, versionCode)
        }.getOrDefault(getString(R.string.settings_version_format, "1.0", 1L))
        binding.tvAppVersion.text = versionText
    }

    private fun setupListeners() {
        binding.rowLanguage.setOnClickListener {
            showLanguageDialog()
        }

        binding.rowBackup.setOnClickListener {
            startActivity(Intent(this, BackupActivity::class.java))
        }

        binding.rowClearData.setOnClickListener {
            showClearAllConfirmDialog()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        latestStats = state.localStats
                        binding.progressSettings.visibility =
                            if (state.isBusy) View.VISIBLE else View.GONE
                        binding.rowClearData.isEnabled = !state.isBusy
                        binding.rowLanguage.isEnabled = !state.isBusy
                        binding.rowBackup.isEnabled = !state.isBusy
                    }
                }

                launch {
                    viewModel.events.collect { uiText ->
                        Toast.makeText(
                            this@SettingsActivity,
                            uiText.resolve(this@SettingsActivity),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun showLanguageDialog() {
        val options = arrayOf(
            getString(R.string.settings_language_vi),
            getString(R.string.settings_language_en)
        )
        val currentCode = LocaleHelper.getCurrentLanguage(this)
        val checkedIndex = if (currentCode == LocaleHelper.LANG_EN) 1 else 0

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_select_language)
            .setSingleChoiceItems(options, checkedIndex) { dialog, which ->
                val chosenCode = if (which == 1) LocaleHelper.LANG_EN else LocaleHelper.LANG_VI
                dialog.dismiss()
                if (chosenCode != currentCode) {
                    LocaleHelper.setLanguage(this, chosenCode)
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showClearAllConfirmDialog() {
        val msg = getString(
            R.string.settings_clear_confirm_msg,
            latestStats.storeCount,
            latestStats.productCount,
            latestStats.sheetCount,
            latestStats.entryCount
        )

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_clear_confirm_title)
            .setMessage(msg)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.btn_clear_all_confirm) { _, _ ->
                viewModel.clearAllData()
            }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.danger_red))
        }
        dialog.show()
    }
}
