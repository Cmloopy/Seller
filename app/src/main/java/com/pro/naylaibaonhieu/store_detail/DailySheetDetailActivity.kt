package com.pro.naylaibaonhieu.store_detail

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.NayLaiApplication
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.AppViewModelFactory
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import com.pro.naylaibaonhieu.databinding.ActivityDailySheetDetailBinding
import com.pro.naylaibaonhieu.product.ProductListActivity
import kotlinx.coroutines.launch

class DailySheetDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDailySheetDetailBinding
    private lateinit var saleEntryAdapter: SaleEntryAdapter

    private var latestProducts: List<ProductEntity> = emptyList()

    private val storeId: Long by lazy { intent.getLongExtra(EXTRA_STORE_ID, -1L) }
    private val sheetId: Long by lazy { intent.getLongExtra(EXTRA_SHEET_ID, -1L) }
    private val initialDateKey: String by lazy {
        intent.getStringExtra(EXTRA_DATE_KEY).orEmpty()
    }

    private val viewModel: DailySheetDetailViewModel by viewModels {
        AppViewModelFactory(
            application = application as NayLaiApplication,
            storeId = storeId,
            sheetId = sheetId,
            dateKey = initialDateKey
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (storeId <= 0L || sheetId <= 0L) {
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityDailySheetDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.dailySheetDetailRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.bottomBarContent
        )

        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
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
        saleEntryAdapter = SaleEntryAdapter { grouped ->
            if (grouped.entries.size == 1) {
                openEditSaleDialog(grouped.entries.first())
            } else {
                val labels = grouped.entries.map { entry ->
                    getString(
                        R.string.choose_entry_to_edit_item,
                        entry.quantity,
                        CurrencyFormatter.format(entry.sellingPrice),
                        CurrencyFormatter.format(entry.revenue)
                    )
                }.toTypedArray()
                MaterialAlertDialogBuilder(this)
                    .setTitle(grouped.productName)
                    .setItems(labels) { _, which ->
                        openEditSaleDialog(grouped.entries[which])
                    }
                    .show()
            }
        }
        binding.rvSaleEntries.apply {
            layoutManager = LinearLayoutManager(this@DailySheetDetailActivity)
            adapter = saleEntryAdapter
        }
    }

    private fun openEditSaleDialog(entry: SaleEntryEntity) {
        SaleDialogHelper.showEditSaleEntryDialog(
            activity = this,
            entry = entry,
            products = latestProducts,
            onUpdateSale = { entryId, newProductId, newQuantity, newSellingPrice, newNote ->
                viewModel.updateSaleEntry(
                    entryId = entryId,
                    newProductId = newProductId,
                    newQuantity = newQuantity,
                    newSellingPrice = newSellingPrice,
                    newNote = newNote
                )
            },
            onDeleteSale = { entryId ->
                viewModel.deleteSaleEntry(entryId)
            }
        )
    }

    private fun setupListeners() {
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
                        val displayDate = DateUtils.formatDisplayDate(state.dateKey)
                        val titleDate = DateUtils.formatShortTabLabel(
                            this@DailySheetDetailActivity,
                            state.dateKey
                        )

                        binding.toolbar.title = getString(R.string.day_detail_title, displayDate)
                        binding.toolbar.subtitle = state.storeName.ifBlank { null }

                        saleEntryAdapter.submitList(state.groupedEntries)

                        val isEmpty = !state.isLoading && state.groupedEntries.isEmpty()
                        binding.layoutEmptyEntries.visibility =
                            if (isEmpty) View.VISIBLE else View.GONE
                        binding.rvSaleEntries.visibility =
                            if (isEmpty) View.GONE else View.VISIBLE

                        binding.tvEmptyEntriesTitle.text =
                            getString(R.string.empty_entries_title, displayDate)
                        binding.tvSheetFooterTitle.text = getString(
                            R.string.sheet_footer_title,
                            titleDate,
                            state.totalQuantity
                        )
                        binding.tvSheetTotalRevenue.text =
                            CurrencyFormatter.format(state.totalRevenue)
                        binding.tvSheetTotalProfit.text =
                            CurrencyFormatter.format(state.totalProfit)
                        binding.tvSheetTotalProfit.setTextColor(
                            ContextCompat.getColor(
                                this@DailySheetDetailActivity,
                                if (state.totalProfit >= 0) R.color.profit_green else R.color.danger_red
                            )
                        )

                        val isToday = state.dateKey == DateUtils.todayKey()
                        updateFooterLayout(isToday)
                    }
                }

                launch {
                    viewModel.events.collect { uiText ->
                        Toast.makeText(
                            this@DailySheetDetailActivity,
                            uiText.resolve(this@DailySheetDetailActivity),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun updateFooterLayout(isToday: Boolean) {
        binding.btnAddSale.visibility = if (isToday) View.VISIBLE else View.GONE
        val density = resources.displayMetrics.density

        if (isToday) {
            binding.layoutSheetStatsRow.orientation = LinearLayout.VERTICAL
            (binding.layoutSheetStatsRow.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                lp.topMargin = (2 * density).toInt()
                binding.layoutSheetStatsRow.layoutParams = lp
            }

            binding.layoutSheetRevenue.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            binding.layoutSheetRevenue.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            binding.layoutSheetProfit.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (1 * density).toInt()
            }
            binding.layoutSheetProfit.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            binding.tvSheetRevenueLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            binding.tvSheetProfitLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            binding.tvSheetTotalRevenue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            binding.tvSheetTotalProfit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        } else {
            binding.layoutSheetStatsRow.orientation = LinearLayout.HORIZONTAL
            (binding.layoutSheetStatsRow.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
                lp.topMargin = (4 * density).toInt()
                binding.layoutSheetStatsRow.layoutParams = lp
            }

            binding.layoutSheetRevenue.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            binding.layoutSheetRevenue.gravity = Gravity.START or Gravity.CENTER_VERTICAL

            binding.layoutSheetProfit.layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            binding.layoutSheetProfit.gravity = Gravity.END or Gravity.CENTER_VERTICAL

            binding.tvSheetRevenueLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            binding.tvSheetProfitLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            binding.tvSheetTotalRevenue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            binding.tvSheetTotalProfit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        }
    }

    companion object {
        const val EXTRA_STORE_ID = "extra_store_id"
        const val EXTRA_SHEET_ID = "extra_sheet_id"
        const val EXTRA_DATE_KEY = "extra_date_key"
    }
}
