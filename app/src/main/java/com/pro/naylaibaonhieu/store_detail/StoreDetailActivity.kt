package com.pro.naylaibaonhieu.store_detail

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.AppViewModelFactory
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.databinding.ActivityStoreDetailBinding
import com.pro.naylaibaonhieu.databinding.DialogMonthYearPickerBinding
import com.pro.naylaibaonhieu.product.ProductListActivity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.YearMonth

class StoreDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStoreDetailBinding
    private lateinit var monthlyGridAdapter: MonthlyGridAdapter

    private var latestProducts: List<ProductEntity> = emptyList()
    private var currentFilterMonth: YearMonth? = null
    private var midnightRolloverJob: Job? = null

    private val storeId: Long by lazy {
        intent.getLongExtra(EXTRA_STORE_ID, -1L)
    }

    private val viewModel: StoreDetailViewModel by viewModels {
        AppViewModelFactory(application as NayLaiApplication, storeId = storeId)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (storeId <= 0L) {
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityStoreDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.storeDetailRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.bottomBarContent
        )

        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.ensureTodaySheet()
        scheduleMidnightRollover()
    }

    override fun onPause() {
        super.onPause()
        midnightRolloverJob?.cancel()
    }

    private fun scheduleMidnightRollover() {
        midnightRolloverJob?.cancel()
        midnightRolloverJob = lifecycleScope.launch {
            while (true) {
                val waitMillis = DateUtils.millisUntilNextMidnight()
                delay(waitMillis)
                viewModel.ensureTodaySheet()
            }
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
        val productsMenu = binding.toolbar.menu.add(0, 200, 0, R.string.menu_products)
        productsMenu.setIcon(R.drawable.ic_inventory)
        productsMenu.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)
        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == 200) {
                openProductManager()
                true
            } else {
                false
            }
        }
    }

    private fun setupRecyclerView() {
        monthlyGridAdapter = MonthlyGridAdapter { sheet ->
            val intent = Intent(this, DailySheetDetailActivity::class.java).apply {
                putExtra(DailySheetDetailActivity.EXTRA_STORE_ID, storeId)
                putExtra(DailySheetDetailActivity.EXTRA_SHEET_ID, sheet.id)
                putExtra(DailySheetDetailActivity.EXTRA_DATE_KEY, sheet.dateKey)
            }
            startActivity(intent)
        }

        val gridLayoutManager = GridLayoutManager(this, 3).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    return if (monthlyGridAdapter.isHeader(position)) 3 else 1
                }
            }
        }

        binding.rvMonthlyGrid.apply {
            layoutManager = gridLayoutManager
            adapter = monthlyGridAdapter
        }
    }

    private fun setupListeners() {
        binding.btnManageProducts.setOnClickListener {
            openProductManager()
        }

        binding.btnFilterMonth.setOnClickListener {
            showMonthYearPickerDialog()
        }

        binding.btnAddSale.setOnClickListener {
            SaleDialogHelper.showAddSaleEntryDialog(
                activity = this,
                products = latestProducts,
                onOpenProductManager = { openProductManager() },
                onRecordSales = { items ->
                    viewModel.recordSales(items)
                }
            )
        }
    }

    private fun openProductManager() {
        val intent = Intent(this, ProductListActivity::class.java).apply {
            putExtra(ProductListActivity.EXTRA_STORE_ID, storeId)
        }
        startActivity(intent)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        latestProducts = state.products

                        binding.toolbar.title = state.storeName.ifBlank {
                            getString(R.string.store_detail_title)
                        }
                        binding.toolbar.subtitle = state.storeDescription.ifBlank { null }

                        binding.tvStoreTotalRevenue.text =
                            CurrencyFormatter.format(state.totalStoreRevenue)
                        binding.tvStoreTotalProfit.text =
                            CurrencyFormatter.format(state.totalStoreProfit)
                        binding.tvStoreInventoryBadge.text = getString(
                            R.string.store_inventory_badge,
                            state.productCount,
                            state.totalRemainingStock
                        )

                        monthlyGridAdapter.submitList(state.gridItems)

                        if (currentFilterMonth != state.selectedFilterMonth) {
                            currentFilterMonth = state.selectedFilterMonth
                            binding.rvMonthlyGrid.scrollToPosition(0)
                        }
                        renderFilterButton(state.selectedFilterMonth)

                        val todayDisplay = DateUtils.formatDisplayDate(state.todayKey)
                        binding.tvTodayQuickTitle.text =
                            getString(R.string.store_today_quick_label, todayDisplay)

                        val todaySheet = state.todaySheet
                        if (todaySheet != null && todaySheet.entryCount > 0) {
                            binding.tvTodayQuickEmpty.visibility = View.GONE
                            binding.layoutTodayQuickStats.visibility = View.VISIBLE
                            binding.tvTodayQuickRevenue.text =
                                CurrencyFormatter.format(todaySheet.totalRevenue)
                            binding.tvTodayQuickProfit.text =
                                CurrencyFormatter.format(todaySheet.totalProfit)
                        } else {
                            binding.tvTodayQuickEmpty.visibility = View.VISIBLE
                            binding.layoutTodayQuickStats.visibility = View.GONE
                        }
                    }
                }

                launch {
                    viewModel.events.collect { uiText ->
                        Toast.makeText(
                            this@StoreDetailActivity,
                            uiText.resolve(this@StoreDetailActivity),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun renderFilterButton(filterMonth: YearMonth?) {
        if (filterMonth == null) {
            binding.btnFilterMonth.setText(R.string.filter_month_all)
            val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)
            val cardBg = ContextCompat.getColor(this, R.color.card_bg)
            binding.btnFilterMonth.backgroundTintList = ColorStateList.valueOf(cardBg)
            binding.btnFilterMonth.setTextColor(primaryColor)
            binding.btnFilterMonth.iconTint = ColorStateList.valueOf(primaryColor)
            binding.btnFilterMonth.strokeColor = ColorStateList.valueOf(primaryColor)
        } else {
            binding.btnFilterMonth.text = getString(
                R.string.filter_month_value,
                filterMonth.monthValue,
                filterMonth.year
            )
            val primaryColor = ContextCompat.getColor(this, R.color.brand_primary)
            val whiteColor = ContextCompat.getColor(this, R.color.white)
            binding.btnFilterMonth.backgroundTintList = ColorStateList.valueOf(primaryColor)
            binding.btnFilterMonth.setTextColor(whiteColor)
            binding.btnFilterMonth.iconTint = ColorStateList.valueOf(whiteColor)
            binding.btnFilterMonth.strokeColor = ColorStateList.valueOf(primaryColor)
        }
    }

    private fun showMonthYearPickerDialog() {
        val pickerBinding = DialogMonthYearPickerBinding.inflate(LayoutInflater.from(this))
        val initial = currentFilterMonth ?: YearMonth.now()
        val currentYear = YearMonth.now().year
        val minYear = minOf(2020, currentYear - 5, initial.year)
        val maxYear = maxOf(currentYear + 5, initial.year)

        val monthLabels = Array(12) { idx ->
            getString(R.string.month_picker_item, idx + 1)
        }
        pickerBinding.pickerMonth.apply {
            minValue = 1
            maxValue = 12
            displayedValues = monthLabels
            value = initial.monthValue
            wrapSelectorWheel = true
        }

        pickerBinding.pickerYear.apply {
            minValue = minYear
            maxValue = maxYear
            value = initial.year
            wrapSelectorWheel = false
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_filter_month_title)
            .setView(pickerBinding.root)
            .setNeutralButton(R.string.filter_month_all) { _, _ ->
                viewModel.setFilterMonth(null)
            }
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_apply_filter) { _, _ ->
                val picked = YearMonth.of(
                    pickerBinding.pickerYear.value,
                    pickerBinding.pickerMonth.value
                )
                viewModel.setFilterMonth(picked)
            }
            .show()
    }

    companion object {
        const val EXTRA_STORE_ID = "extra_store_id"
    }
}
