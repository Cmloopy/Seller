package com.pro.naylaibaonhieu.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.AppViewModelFactory
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.data.model.StoreSummary
import com.pro.naylaibaonhieu.databinding.ActivityHomeBinding
import com.pro.naylaibaonhieu.databinding.DialogStoreBinding
import com.pro.naylaibaonhieu.settings.SettingsActivity
import com.pro.naylaibaonhieu.store_detail.StoreDetailActivity
import kotlinx.coroutines.launch

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding

    private val viewModel: HomeViewModel by viewModels {
        AppViewModelFactory(application as NayLaiApplication)
    }

    private lateinit var storeAdapter: StoreAdapter

    private val searchBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            setSearchBarVisible(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.homeRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.scrollHome,
            floatingActionButton = binding.fabAddStore
        )

        onBackPressedDispatcher.addCallback(this, searchBackCallback)
        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
        binding.homeRoot.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTodayDate()
        if (!binding.tilSearchStore.isVisible) {
            binding.etSearchStore.clearFocus()
            binding.homeRoot.requestFocus()
        }
    }

    private fun setupToolbar() {
        val searchMenu = binding.toolbar.menu.add(0, MENU_SEARCH, 0, R.string.menu_search)
        searchMenu.setIcon(R.drawable.ic_search)
        searchMenu.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)

        val settingsMenu = binding.toolbar.menu.add(0, MENU_SETTINGS, 1, R.string.menu_settings)
        settingsMenu.setIcon(R.drawable.ic_settings)
        settingsMenu.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MENU_SEARCH -> {
                    setSearchBarVisible(!binding.tilSearchStore.isVisible)
                    true
                }
                MENU_SETTINGS -> {
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }
    }

    private fun setSearchBarVisible(visible: Boolean) {
        if (binding.tilSearchStore.isVisible == visible) return

        val transition = AutoTransition().apply {
            duration = 220L
            interpolator = FastOutSlowInInterpolator()
        }
        TransitionManager.beginDelayedTransition(binding.homeContentContainer, transition)

        val insetsController = WindowInsetsControllerCompat(window, binding.etSearchStore)
        if (visible) {
            binding.tilSearchStore.visibility = View.VISIBLE
            searchBackCallback.isEnabled = true
            binding.scrollHome.smoothScrollTo(0, 0)
            binding.etSearchStore.requestFocus()
            binding.etSearchStore.post {
                insetsController.show(WindowInsetsCompat.Type.ime())
            }
        } else {
            binding.etSearchStore.setText("")
            binding.etSearchStore.clearFocus()
            binding.homeRoot.requestFocus()
            insetsController.hide(WindowInsetsCompat.Type.ime())
            binding.tilSearchStore.visibility = View.GONE
            searchBackCallback.isEnabled = false
        }
    }

    private fun setupRecyclerView() {
        storeAdapter = StoreAdapter(
            onClickStore = { summary ->
                val intent = Intent(this, StoreDetailActivity::class.java).apply {
                    putExtra(StoreDetailActivity.EXTRA_STORE_ID, summary.id)
                }
                startActivity(intent)
            },
            onEditStore = { summary ->
                showCreateOrEditStoreDialog(summary)
            },
            onDeleteStore = { summary ->
                showDeleteStoreConfirm(summary)
            }
        )

        binding.rvStores.apply {
            layoutManager = LinearLayoutManager(this@HomeActivity)
            adapter = storeAdapter
        }
    }

    private fun setupListeners() {
        binding.fabAddStore.setOnClickListener {
            showCreateOrEditStoreDialog(null)
        }

        binding.etSearchStore.doAfterTextChanged { editable ->
            viewModel.setSearchQuery(editable?.toString().orEmpty())
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        binding.tvOverviewDate.text =
                            getString(R.string.today_with_date, state.todayDisplayDate)

                        storeAdapter.submitList(state.stores)

                        val isEmpty = !state.isLoading && state.stores.isEmpty()
                        val hasStores = state.stores.isNotEmpty()
                        binding.layoutStoresHeader.visibility = if (hasStores) View.VISIBLE else View.GONE
                        binding.layoutEmptyStores.visibility = if (isEmpty) View.VISIBLE else View.GONE
                        binding.rvStores.visibility = if (hasStores) View.VISIBLE else View.GONE
                    }
                }

                launch {
                    viewModel.events.collect { uiText ->
                        Toast.makeText(
                            this@HomeActivity,
                            uiText.resolve(this@HomeActivity),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun showCreateOrEditStoreDialog(existing: StoreSummary?) {
        val dialogBinding = DialogStoreBinding.inflate(LayoutInflater.from(this))
        if (existing != null) {
            dialogBinding.etStoreName.setText(existing.name)
            dialogBinding.etStoreDesc.setText(existing.description)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (existing == null) R.string.dialog_create_store_title
                else R.string.dialog_edit_store_title
            )
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(
                if (existing == null) R.string.btn_create_store else R.string.action_save,
                null
            )
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val name = dialogBinding.etStoreName.text?.toString().orEmpty().trim()
                val desc = dialogBinding.etStoreDesc.text?.toString().orEmpty().trim()
                if (name.isEmpty()) {
                    dialogBinding.tilStoreName.error = getString(R.string.error_store_name_required)
                    return@setOnClickListener
                }
                dialogBinding.tilStoreName.error = null
                if (existing == null) {
                    viewModel.createStore(name, desc)
                } else {
                    viewModel.updateStore(existing, name, desc)
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showDeleteStoreConfirm(summary: StoreSummary) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.dialog_delete_store_title, summary.name))
            .setMessage(R.string.dialog_delete_store_msg)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewModel.deleteStore(summary)
            }
            .show()
    }

    companion object {
        private const val MENU_SEARCH = 100
        private const val MENU_SETTINGS = 101
    }
}
