package com.pro.naylaibaonhieu.backup

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.AppViewModelFactory
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.data.model.BackupData
import com.pro.naylaibaonhieu.data.model.BackupPreview
import com.pro.naylaibaonhieu.databinding.ActivityBackupBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding
    private var pendingExportJson: String? = null

    private val viewModel: BackupViewModel by viewModels {
        AppViewModelFactory(application as NayLaiApplication)
    }

    private val createDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            writeJsonToUri(uri, json)
        }
    }

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            readJsonFromUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.backupRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.scrollBackup
        )

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnExportSave.setOnClickListener {
            viewModel.prepareExport(forShare = false)
        }

        binding.btnExportShare.setOnClickListener {
            viewModel.prepareExport(forShare = true)
        }

        binding.btnImportFile.setOnClickListener {
            openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }

        observeViewModel()
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        val s = state.localStats
                        binding.tvLocalStats.text = getString(
                            R.string.backup_local_stats_format,
                            s.storeCount,
                            s.productCount,
                            s.sheetCount,
                            s.entryCount
                        )

                        binding.progressBackup.visibility =
                            if (state.isBusy) View.VISIBLE else View.GONE
                        binding.btnExportSave.isEnabled = !state.isBusy
                        binding.btnExportShare.isEnabled = !state.isBusy
                        binding.btnImportFile.isEnabled = !state.isBusy
                    }
                }

                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            is BackupEvent.ExportReadyForSave -> {
                                pendingExportJson = event.jsonContent
                                val fileName =
                                    "Seller_${DateUtils.currentFileTimestamp()}.json"
                                createDocumentLauncher.launch(fileName)
                            }
                            is BackupEvent.ExportReadyForShare -> {
                                shareJsonFile(event.jsonContent)
                            }
                            is BackupEvent.ImportPreviewReady -> {
                                showImportModeDialog(event.data, event.preview)
                            }
                            is BackupEvent.Message -> {
                                Toast.makeText(
                                    this@BackupActivity,
                                    event.text.resolve(this@BackupActivity),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun writeJsonToUri(uri: Uri, json: String) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException(getString(R.string.err_write_selected_file))
                }
            }
            result.onSuccess {
                Toast.makeText(
                    this@BackupActivity,
                    R.string.msg_export_success,
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { err ->
                Toast.makeText(
                    this@BackupActivity,
                    getString(R.string.msg_export_write_error, err.message.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun shareJsonFile(json: String) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(cacheDir, "backups").apply { mkdirs() }
                    val file = File(dir, "Seller_${DateUtils.currentFileTimestamp()}.json")
                    file.writeText(json, Charsets.UTF_8)
                    FileProvider.getUriForFile(
                        this@BackupActivity,
                        "${packageName}.fileprovider",
                        file
                    )
                }
            }
            result.onSuccess { contentUri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_backup_subject))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(
                    Intent.createChooser(shareIntent, getString(R.string.share_backup_chooser))
                )
            }.onFailure { err ->
                Toast.makeText(
                    this@BackupActivity,
                    getString(R.string.msg_share_error, err.message.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun readJsonFromUri(uri: Uri) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: throw IllegalStateException(getString(R.string.err_read_selected_file))
                }
            }
            result.onSuccess { json ->
                viewModel.parseBackupFile(json)
            }.onFailure { err ->
                Toast.makeText(
                    this@BackupActivity,
                    getString(R.string.msg_read_file_error, err.message.orEmpty()),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showImportModeDialog(data: BackupData, preview: BackupPreview) {
        val message = getString(
            R.string.dialog_import_preview,
            DateUtils.formatDateTime(preview.exportedAt),
            preview.storeCount,
            preview.productCount,
            preview.sheetCount,
            preview.entryCount
        )

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_import_confirm_title)
            .setMessage(message)
            .setNeutralButton(R.string.action_cancel, null)
            .setNegativeButton(R.string.btn_import_replace) { _, _ ->
                viewModel.confirmImport(data, replaceExisting = true)
            }
            .setPositiveButton(R.string.btn_import_merge) { _, _ ->
                viewModel.confirmImport(data, replaceExisting = false)
            }
            .show()
    }
}
