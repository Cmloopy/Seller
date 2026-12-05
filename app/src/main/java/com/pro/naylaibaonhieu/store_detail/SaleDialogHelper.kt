package com.pro.naylaibaonhieu.store_detail

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.DateUtils
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.SaleEntryEntity
import com.pro.naylaibaonhieu.data.repository.SaleItemInput
import com.pro.naylaibaonhieu.databinding.DialogMultiSaleEntryBinding
import com.pro.naylaibaonhieu.databinding.DialogPickProductBinding
import com.pro.naylaibaonhieu.databinding.DialogSaleEntryBinding
import com.pro.naylaibaonhieu.databinding.ItemPickProductBinding
import com.pro.naylaibaonhieu.databinding.ItemSaleEntryDraftBinding
import java.text.Normalizer

object SaleDialogHelper {

    private class DraftSaleRow(
        val binding: ItemSaleEntryDraftBinding,
        var selectedProduct: ProductEntity? = null
    )

    private fun normalizeForSearch(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
        return normalized.lowercase().trim()
    }

    private fun formatProductLabel(product: ProductEntity): String = product.name

    private class PickProductAdapter(
        private val activity: Activity,
        private val currentSelectedId: Long?,
        private val inOrderProductIds: Set<Long>,
        private val onPick: (ProductEntity) -> Unit
    ) : RecyclerView.Adapter<PickProductAdapter.ViewHolder>() {

        private var items: List<ProductEntity> = emptyList()

        fun submitList(newItems: List<ProductEntity>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemPickProductBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        inner class ViewHolder(
            private val binding: ItemPickProductBinding
        ) : RecyclerView.ViewHolder(binding.root) {

            fun bind(product: ProductEntity) {
                binding.tvPickProductName.text = product.name
                binding.tvPickProductMeta.text = activity.getString(
                    R.string.pick_product_meta_format,
                    product.remainingQuantity,
                    CurrencyFormatter.format(product.sellingPrice)
                )
                val metaColor = if (product.remainingQuantity <= 0) {
                    R.color.danger_red
                } else {
                    R.color.text_secondary
                }
                binding.tvPickProductMeta.setTextColor(
                    ContextCompat.getColor(activity, metaColor)
                )

                when {
                    product.id == currentSelectedId -> {
                        binding.tvPickProductBadge.visibility = View.VISIBLE
                        binding.tvPickProductBadge.setText(R.string.pick_product_selected_badge)
                    }
                    product.id in inOrderProductIds -> {
                        binding.tvPickProductBadge.visibility = View.VISIBLE
                        binding.tvPickProductBadge.setText(R.string.pick_product_in_order_badge)
                    }
                    else -> {
                        binding.tvPickProductBadge.visibility = View.GONE
                    }
                }

                binding.root.setOnClickListener { onPick(product) }
            }
        }
    }

    private fun showProductPickerDialog(
        activity: Activity,
        products: List<ProductEntity>,
        currentSelectedId: Long?,
        inOrderProductIds: Set<Long> = emptySet(),
        onPickProduct: (ProductEntity) -> Unit
    ) {
        val pickerBinding = DialogPickProductBinding.inflate(LayoutInflater.from(activity))
        val indexedProducts = products.map { it to normalizeForSearch(it.name) }

        lateinit var pickerDialog: androidx.appcompat.app.AlertDialog
        val adapter = PickProductAdapter(
            activity = activity,
            currentSelectedId = currentSelectedId,
            inOrderProductIds = inOrderProductIds,
            onPick = { picked ->
                onPickProduct(picked)
                pickerDialog.dismiss()
            }
        )

        fun applyFilter(rawQuery: String) {
            val normalizedQuery = normalizeForSearch(rawQuery)
            val filtered = if (normalizedQuery.isEmpty()) {
                products
            } else {
                indexedProducts
                    .filter { (_, normalizedName) -> normalizedName.contains(normalizedQuery) }
                    .map { (product, _) -> product }
            }
            adapter.submitList(filtered)
            val isEmpty = filtered.isEmpty()
            pickerBinding.tvEmptyPickProduct.visibility = if (isEmpty) View.VISIBLE else View.GONE
            pickerBinding.rvPickProducts.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }

        pickerBinding.rvPickProducts.apply {
            layoutManager = LinearLayoutManager(activity)
            this.adapter = adapter
        }
        applyFilter("")

        pickerBinding.etSearchPickProduct.doAfterTextChanged { editable ->
            applyFilter(editable?.toString().orEmpty())
        }

        pickerDialog = MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.dialog_pick_product_title)
            .setView(pickerBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        pickerDialog.show()
    }

    fun showAddSaleEntryDialog(
        activity: Activity,
        products: List<ProductEntity>,
        onOpenProductManager: () -> Unit,
        onRecordSales: (List<SaleItemInput>) -> Unit
    ) {
        if (products.isEmpty()) {
            MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.dialog_no_products_title)
                .setMessage(R.string.dialog_no_products_msg)
                .setNegativeButton(R.string.action_close, null)
                .setPositiveButton(R.string.btn_add_product_now) { _, _ ->
                    onOpenProductManager()
                }
                .show()
            return
        }

        val dialogBinding = DialogMultiSaleEntryBinding.inflate(LayoutInflater.from(activity))
        val todayDisplay = DateUtils.formatDisplayDate(DateUtils.todayKey())
        dialogBinding.tvTargetDateHint.text =
            activity.getString(R.string.sale_target_date_hint, todayDisplay)

        val draftRows = mutableListOf<DraftSaleRow>()

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.dialog_add_sale_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.btn_save_to_sheet, null)
            .create()

        fun updatePositiveButtonText() {
            val positiveBtn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE) ?: return
            positiveBtn.text = if (draftRows.size > 1) {
                activity.getString(R.string.btn_save_to_sheet_count, draftRows.size)
            } else {
                activity.getString(R.string.btn_save_to_sheet)
            }
        }

        fun refreshRowHeadersAndSummary() {
            var totalQty = 0
            var totalRevenue = 0L
            var totalProfit = 0L

            draftRows.forEachIndexed { index, row ->
                row.binding.tvRowIndex.text = activity.getString(R.string.sale_row_index, index + 1)
                row.binding.btnRemoveRow.visibility =
                    if (draftRows.size > 1) View.VISIBLE else View.GONE

                val qty = row.binding.etSaleQty.text?.toString()?.trim()?.toIntOrNull() ?: 0
                val price = CurrencyFormatter.parseLong(
                    row.binding.etSalePrice.text?.toString().orEmpty()
                ) ?: 0L
                val rowRevenue = price * qty
                val rowCost = (row.selectedProduct?.costPrice ?: 0L) * qty
                val rowProfit = rowRevenue - rowCost

                totalQty += qty
                totalRevenue += rowRevenue
                totalProfit += rowProfit
            }

            dialogBinding.tvMultiSummaryHeader.text = activity.getString(
                R.string.sale_multi_summary_header,
                draftRows.size,
                totalQty
            )
            dialogBinding.tvSaleRevenuePreview.text = activity.getString(
                R.string.preview_sale_revenue,
                CurrencyFormatter.format(totalRevenue)
            )
            dialogBinding.tvSaleProfitPreview.text = activity.getString(
                R.string.preview_sale_profit,
                CurrencyFormatter.format(totalProfit)
            )
            dialogBinding.tvSaleProfitPreview.setTextColor(
                ContextCompat.getColor(
                    activity,
                    if (totalProfit >= 0) R.color.profit_green else R.color.danger_red
                )
            )

            updatePositiveButtonText()
        }

        fun pickDefaultProductForNewRow(): ProductEntity {
            val usedIds = draftRows.mapNotNull { it.selectedProduct?.id }.toSet()
            return products.firstOrNull { it.remainingQuantity > 0 && it.id !in usedIds }
                ?: products.firstOrNull { it.id !in usedIds }
                ?: products.firstOrNull { it.remainingQuantity > 0 }
                ?: products.first()
        }

        fun addSaleRow(defaultProduct: ProductEntity, scrollToBottom: Boolean) {
            val rowBinding = ItemSaleEntryDraftBinding.inflate(
                LayoutInflater.from(activity),
                dialogBinding.layoutSaleRows,
                false
            )
            val row = DraftSaleRow(rowBinding)

            fun applyProductSelection(product: ProductEntity) {
                row.selectedProduct = product
                rowBinding.tilSelectProduct.error = null
                rowBinding.actvProduct.setText(formatProductLabel(product), false)
                rowBinding.etSalePrice.setText(product.sellingPrice.toString())
                rowBinding.tvSelectedProductStock.text = activity.getString(
                    R.string.sale_row_stock_hint,
                    product.remainingQuantity,
                    CurrencyFormatter.format(product.costPrice)
                )
                val stockColor =
                    if (product.remainingQuantity <= 0) R.color.danger_red else R.color.text_secondary
                rowBinding.tvSelectedProductStock.setTextColor(
                    ContextCompat.getColor(activity, stockColor)
                )
                refreshRowHeadersAndSummary()
            }

            applyProductSelection(defaultProduct)

            val openPicker = {
                val inOrderIds = draftRows.mapNotNull { it.selectedProduct?.id }.toSet()
                showProductPickerDialog(
                    activity = activity,
                    products = products,
                    currentSelectedId = row.selectedProduct?.id,
                    inOrderProductIds = inOrderIds,
                    onPickProduct = { picked ->
                        applyProductSelection(picked)
                    }
                )
            }
            rowBinding.actvProduct.setOnClickListener { openPicker() }
            rowBinding.tilSelectProduct.setEndIconOnClickListener { openPicker() }

            rowBinding.etSaleQty.doAfterTextChanged {
                rowBinding.tilSaleQty.error = null
                refreshRowHeadersAndSummary()
            }
            rowBinding.etSalePrice.doAfterTextChanged {
                rowBinding.tilSalePrice.error = null
                refreshRowHeadersAndSummary()
            }

            rowBinding.btnRemoveRow.setOnClickListener {
                if (draftRows.size > 1) {
                    draftRows.remove(row)
                    dialogBinding.layoutSaleRows.removeView(rowBinding.root)
                    refreshRowHeadersAndSummary()
                }
            }

            draftRows.add(row)
            dialogBinding.layoutSaleRows.addView(rowBinding.root)
            refreshRowHeadersAndSummary()

            if (scrollToBottom) {
                dialogBinding.scrollMultiSale.post {
                    dialogBinding.scrollMultiSale.smoothScrollTo(
                        0,
                        dialogBinding.btnAddMoreRow.bottom
                    )
                }
            }
        }

        addSaleRow(pickDefaultProductForNewRow(), scrollToBottom = false)

        dialogBinding.btnAddMoreRow.setOnClickListener {
            if (products.size <= 1) {
                addSaleRow(pickDefaultProductForNewRow(), scrollToBottom = true)
            } else {
                val inOrderIds = draftRows.mapNotNull { it.selectedProduct?.id }.toSet()
                showProductPickerDialog(
                    activity = activity,
                    products = products,
                    currentSelectedId = null,
                    inOrderProductIds = inOrderIds,
                    onPickProduct = { picked ->
                        addSaleRow(picked, scrollToBottom = true)
                    }
                )
            }
        }

        dialog.setOnShowListener {
            updatePositiveButtonText()
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                var allValid = true
                val requestedByProductId = mutableMapOf<Long, Int>()
                val rowCountByProductId = mutableMapOf<Long, Int>()
                val validatedItems = mutableListOf<SaleItemInput>()

                draftRows.forEach { row ->
                    val product = row.selectedProduct
                    if (product == null) {
                        row.binding.tilSelectProduct.error =
                            activity.getString(R.string.error_select_product)
                        allValid = false
                    } else {
                        row.binding.tilSelectProduct.error = null
                    }

                    val qty = row.binding.etSaleQty.text?.toString()?.trim()?.toIntOrNull()
                    if (qty == null || qty <= 0) {
                        row.binding.tilSaleQty.error =
                            activity.getString(R.string.error_qty_gt_zero)
                        allValid = false
                    } else {
                        row.binding.tilSaleQty.error = null
                    }

                    val price = CurrencyFormatter.parseLong(
                        row.binding.etSalePrice.text?.toString().orEmpty()
                    )
                    if (price == null || price < 0) {
                        row.binding.tilSalePrice.error =
                            activity.getString(R.string.error_invalid_selling_price)
                        allValid = false
                    } else {
                        row.binding.tilSalePrice.error = null
                    }

                    if (product != null && qty != null && qty > 0) {
                        requestedByProductId[product.id] =
                            (requestedByProductId[product.id] ?: 0) + qty
                        rowCountByProductId[product.id] =
                            (rowCountByProductId[product.id] ?: 0) + 1
                    }

                    if (product != null && qty != null && qty > 0 && price != null && price >= 0) {
                        validatedItems.add(
                            SaleItemInput(
                                productId = product.id,
                                quantity = qty,
                                sellingPriceOverride = price,
                                note = ""
                            )
                        )
                    }
                }

                // Kiểm tra tổng số lượng gộp theo từng mặt hàng so với tồn kho
                draftRows.forEach { row ->
                    val product = row.selectedProduct ?: return@forEach
                    val qty = row.binding.etSaleQty.text?.toString()?.trim()?.toIntOrNull()
                    if (qty == null || qty <= 0) return@forEach

                    val totalRequested = requestedByProductId[product.id] ?: 0
                    if (totalRequested > product.remainingQuantity) {
                        val appearsMultipleTimes = (rowCountByProductId[product.id] ?: 0) > 1
                        row.binding.tilSaleQty.error = if (appearsMultipleTimes) {
                            activity.getString(
                                R.string.error_stock_limit_total,
                                totalRequested,
                                product.remainingQuantity
                            )
                        } else {
                            activity.getString(
                                R.string.error_stock_limit,
                                product.remainingQuantity
                            )
                        }
                        allValid = false
                    }
                }

                if (!allValid || validatedItems.size != draftRows.size) {
                    return@setOnClickListener
                }

                onRecordSales(validatedItems)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    fun showEditSaleEntryDialog(
        activity: Activity,
        entry: SaleEntryEntity,
        products: List<ProductEntity>,
        onUpdateSale: (
            entryId: Long,
            newProductId: Long?,
            newQuantity: Int,
            newSellingPrice: Long,
            newNote: String
        ) -> Unit,
        onDeleteSale: (entryId: Long) -> Unit
    ) {
        val dialogBinding = DialogSaleEntryBinding.inflate(LayoutInflater.from(activity))
        dialogBinding.tvTargetDateHint.text = activity.getString(
            R.string.edit_sale_hint,
            entry.productName
        )

        var selectedProduct: ProductEntity? =
            products.firstOrNull { it.id == entry.productId }

        if (selectedProduct != null) {
            dialogBinding.actvProduct.setText(formatProductLabel(selectedProduct), false)
            val maxAllowed = selectedProduct.remainingQuantity + entry.quantity
            dialogBinding.tvSelectedProductStock.text = activity.getString(
                R.string.edit_stock_max_hint,
                selectedProduct.remainingQuantity,
                maxAllowed
            )
        } else {
            dialogBinding.actvProduct.setText(
                activity.getString(R.string.deleted_product_label, entry.productName),
                false
            )
            dialogBinding.tvSelectedProductStock.text = activity.getString(
                R.string.deleted_product_cost_hint,
                CurrencyFormatter.format(entry.costPrice)
            )
        }

        dialogBinding.etSaleQty.setText(entry.quantity.toString())
        dialogBinding.etSalePrice.setText(entry.sellingPrice.toString())

        val updatePreview = {
            val qty = dialogBinding.etSaleQty.text?.toString()?.trim()?.toIntOrNull() ?: 0
            val price = CurrencyFormatter.parseLong(
                dialogBinding.etSalePrice.text?.toString().orEmpty()
            ) ?: 0L
            val unitCost = selectedProduct?.let {
                if (it.id == entry.productId) entry.costPrice else it.costPrice
            } ?: entry.costPrice
            val revenue = price * qty
            val profit = (price - unitCost) * qty

            dialogBinding.tvSaleRevenuePreview.text = activity.getString(
                R.string.preview_sale_revenue,
                CurrencyFormatter.format(revenue)
            )
            dialogBinding.tvSaleProfitPreview.text = activity.getString(
                R.string.preview_sale_profit,
                CurrencyFormatter.format(profit)
            )
            dialogBinding.tvSaleProfitPreview.setTextColor(
                ContextCompat.getColor(
                    activity,
                    if (profit >= 0) R.color.profit_green else R.color.danger_red
                )
            )
        }

        if (products.isNotEmpty()) {
            val openPicker = {
                showProductPickerDialog(
                    activity = activity,
                    products = products,
                    currentSelectedId = selectedProduct?.id,
                    onPickProduct = { picked ->
                        selectedProduct = picked
                        dialogBinding.actvProduct.setText(
                            formatProductLabel(picked),
                            false
                        )
                        dialogBinding.etSalePrice.setText(picked.sellingPrice.toString())
                        val maxAllowed = if (picked.id == entry.productId) {
                            picked.remainingQuantity + entry.quantity
                        } else {
                            picked.remainingQuantity
                        }
                        dialogBinding.tvSelectedProductStock.text = activity.getString(
                            R.string.edit_stock_max_hint,
                            picked.remainingQuantity,
                            maxAllowed
                        )
                        updatePreview()
                    }
                )
            }
            dialogBinding.actvProduct.setOnClickListener { openPicker() }
            dialogBinding.tilSelectProduct.setEndIconOnClickListener { openPicker() }
        }

        updatePreview()
        dialogBinding.etSaleQty.doAfterTextChanged { updatePreview() }
        dialogBinding.etSalePrice.doAfterTextChanged { updatePreview() }

        val dialog = MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.dialog_edit_sale_title)
            .setView(dialogBinding.root)
            .setNeutralButton(R.string.action_cancel, null)
            .setNegativeButton(R.string.btn_delete_entry, null)
            .setPositiveButton(R.string.btn_save_edit, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).apply {
                setTextColor(ContextCompat.getColor(activity, R.color.danger_red))
                setOnClickListener {
                    MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.confirm_delete_entry_title)
                        .setMessage(
                            activity.getString(
                                R.string.confirm_delete_entry_msg,
                                entry.quantity
                            )
                        )
                        .setNegativeButton(R.string.action_no, null)
                        .setPositiveButton(R.string.action_delete) { _, _ ->
                            onDeleteSale(entry.id)
                            dialog.dismiss()
                        }
                        .show()
                }
            }

            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val qty = dialogBinding.etSaleQty.text?.toString()?.trim()?.toIntOrNull()
                if (qty == null || qty <= 0) {
                    dialogBinding.tilSaleQty.error =
                        activity.getString(R.string.error_qty_positive)
                    return@setOnClickListener
                }

                val targetProduct = selectedProduct
                if (targetProduct != null) {
                    val maxAllowed = if (targetProduct.id == entry.productId) {
                        targetProduct.remainingQuantity + entry.quantity
                    } else {
                        targetProduct.remainingQuantity
                    }
                    if (qty > maxAllowed) {
                        dialogBinding.tilSaleQty.error = activity.getString(
                            R.string.error_not_enough_stock_max,
                            maxAllowed
                        )
                        return@setOnClickListener
                    }
                }
                dialogBinding.tilSaleQty.error = null

                val price = CurrencyFormatter.parseLong(
                    dialogBinding.etSalePrice.text?.toString().orEmpty()
                )
                if (price == null || price < 0) {
                    dialogBinding.tilSalePrice.error =
                        activity.getString(R.string.error_invalid_selling_price)
                    return@setOnClickListener
                }
                dialogBinding.tilSalePrice.error = null

                onUpdateSale(entry.id, targetProduct?.id, qty, price, "")
                dialog.dismiss()
            }
        }
        dialog.show()
    }
}
