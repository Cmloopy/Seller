package com.pro.naylaibaonhieu.product

import android.Manifest
import android.app.Dialog
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.ImageViewCompat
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
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.EdgeToEdgeHelper
import com.pro.naylaibaonhieu.common.ImageStorageHelper
import com.pro.naylaibaonhieu.data.model.ProductEntity
import com.pro.naylaibaonhieu.data.model.ProductWithStats
import com.pro.naylaibaonhieu.databinding.ActivityProductListBinding
import com.pro.naylaibaonhieu.databinding.DialogFullImageBinding
import com.pro.naylaibaonhieu.databinding.DialogProductBinding
import com.pro.naylaibaonhieu.databinding.DialogRestockBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ProductListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductListBinding
    private lateinit var productAdapter: ProductAdapter

    private var activePhotoCallback: ((String) -> Unit)? = null
    private var pendingCameraUri: Uri? = null
    private var pendingCameraFile: File? = null

    private val storeId: Long by lazy {
        intent.getLongExtra(EXTRA_STORE_ID, -1L)
    }

    private val viewModel: ProductListViewModel by viewModels {
        AppViewModelFactory(application as NayLaiApplication, storeId = storeId)
    }

    private val pickMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            importSelectedImageUri(uri)
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val tempFile = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            importSelectedImageUri(uri, tempFileToClean = tempFile)
        } else {
            tempFile?.delete()
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCamera()
        } else {
            Toast.makeText(
                this,
                R.string.msg_camera_permission_needed,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val searchBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            setSearchBarVisible(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (storeId <= 0L) {
            finish()
            return
        }

        enableEdgeToEdge()
        binding = ActivityProductListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        EdgeToEdgeHelper.applyToolbarAndContentInsets(
            activity = this,
            rootView = binding.productListRoot,
            toolbar = binding.toolbar,
            bottomPaddedView = binding.rvProducts,
            floatingActionButton = binding.fabAddProduct
        )

        onBackPressedDispatcher.addCallback(this, searchBackCallback)
        setupToolbar()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
        binding.productListRoot.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        if (!binding.tilSearchProduct.isVisible) {
            binding.etSearchProduct.clearFocus()
            binding.productListRoot.requestFocus()
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }

        val searchMenu = binding.toolbar.menu.add(0, MENU_SEARCH, 0, R.string.menu_search)
        searchMenu.setIcon(R.drawable.ic_search)
        searchMenu.setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_ALWAYS)

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MENU_SEARCH -> {
                    setSearchBarVisible(!binding.tilSearchProduct.isVisible)
                    true
                }
                else -> false
            }
        }
    }

    private fun setSearchBarVisible(visible: Boolean) {
        if (binding.tilSearchProduct.isVisible == visible) return

        val transition = AutoTransition().apply {
            duration = 220L
            interpolator = FastOutSlowInInterpolator()
        }
        TransitionManager.beginDelayedTransition(binding.productListContentContainer, transition)

        val insetsController = WindowInsetsControllerCompat(window, binding.etSearchProduct)
        if (visible) {
            binding.tilSearchProduct.visibility = View.VISIBLE
            searchBackCallback.isEnabled = true
            if (productAdapter.itemCount > 0) {
                binding.rvProducts.scrollToPosition(0)
            }
            binding.etSearchProduct.requestFocus()
            binding.etSearchProduct.post {
                insetsController.show(WindowInsetsCompat.Type.ime())
            }
        } else {
            binding.etSearchProduct.setText("")
            binding.etSearchProduct.clearFocus()
            binding.productListRoot.requestFocus()
            insetsController.hide(WindowInsetsCompat.Type.ime())
            binding.tilSearchProduct.visibility = View.GONE
            searchBackCallback.isEnabled = false
        }
    }

    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(
            onClickProduct = { item -> showProductActionDialog(item) },
            onClickRestock = { item -> showRestockDialog(item.product) },
            onClickImage = { item -> showFullImageDialog(item.product) }
        )
        binding.rvProducts.apply {
            layoutManager = LinearLayoutManager(this@ProductListActivity)
            adapter = productAdapter
        }
    }

    private fun setupListeners() {
        binding.fabAddProduct.setOnClickListener {
            showCreateOrEditProductDialog(null)
        }

        binding.etSearchProduct.doAfterTextChanged { editable ->
            viewModel.setSearchQuery(editable?.toString().orEmpty())
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        val titleName = state.storeName.ifBlank { getString(R.string.menu_products) }
                        binding.toolbar.title = getString(R.string.products_title_prefix, titleName)
                        binding.tvTotalImportValue.text =
                            CurrencyFormatter.format(state.totalImportValue)
                        binding.tvStoreTotalRevenue.text =
                            CurrencyFormatter.format(state.totalRevenue)
                        binding.tvStoreTotalProfit.text =
                            CurrencyFormatter.format(state.totalProfit)
                        binding.tvStoreTotalProfit.setTextColor(
                            ContextCompat.getColor(
                                this@ProductListActivity,
                                if (state.totalProfit >= 0) R.color.profit_green else R.color.danger_red
                            )
                        )
                        binding.tvTotalProductTypes.text = getString(
                            R.string.product_types_count_format,
                            state.totalProductTypes
                        )
                        binding.tvTotalRemainingCount.text = getString(
                            R.string.product_remaining_count_format,
                            state.totalRemainingQuantity
                        )

                        productAdapter.submitList(state.products)

                        val isEmpty = !state.isLoading && state.products.isEmpty()
                        binding.layoutEmptyProducts.visibility =
                            if (isEmpty) View.VISIBLE else View.GONE
                        binding.rvProducts.visibility = if (isEmpty) View.GONE else View.VISIBLE
                    }
                }

                launch {
                    viewModel.events.collect { uiText ->
                        Toast.makeText(
                            this@ProductListActivity,
                            uiText.resolve(this@ProductListActivity),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    private fun importSelectedImageUri(uri: Uri, tempFileToClean: File? = null) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val savedPath = ImageStorageHelper.saveImageFromUri(this@ProductListActivity, uri)
                    tempFileToClean?.delete()
                    savedPath
                }
            }
            result.onSuccess { path ->
                activePhotoCallback?.invoke(path)
            }.onFailure { err ->
                tempFileToClean?.delete()
                Toast.makeText(
                    this@ProductListActivity,
                    getString(R.string.msg_save_image_error, err.message.orEmpty()),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun requestCameraAndTakePhoto() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        runCatching {
            val (uri, file) = ImageStorageHelper.createTempCameraUri(this)
            pendingCameraUri = uri
            pendingCameraFile = file
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            Toast.makeText(
                this,
                getString(R.string.msg_open_camera_error, err.message.orEmpty()),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showFullImageDialog(product: ProductEntity) {
        val bitmap = ImageStorageHelper.decodeSampledBitmap(product.imagePath, 1200) ?: return
        val fullBinding = DialogFullImageBinding.inflate(LayoutInflater.from(this))
        fullBinding.tvFullImageTitle.text = product.name
        fullBinding.ivFullProductImage.setImageBitmap(bitmap)

        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(fullBinding.root)
        dialog.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            WindowCompat.setDecorFitsSystemWindows(this, false)
            WindowInsetsControllerCompat(this, decorView).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }

        val density = resources.displayMetrics.density
        val baseTopPad = (12 * density).toInt()
        val baseHorizontalPad = (16 * density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(fullBinding.layoutFullImageTopBar) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(
                left = baseHorizontalPad + sysBars.left,
                top = baseTopPad + sysBars.top,
                right = baseHorizontalPad + sysBars.right
            )
            insets
        }

        fullBinding.btnCloseFullImage.setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun showProductActionDialog(item: ProductWithStats) {
        val hasImage = item.product.imagePath.isNotBlank() && File(item.product.imagePath).exists()
        val options = if (hasImage) {
            arrayOf(
                getString(R.string.product_action_view_image),
                getString(R.string.product_action_edit),
                getString(R.string.product_action_restock),
                getString(R.string.product_action_delete)
            )
        } else {
            arrayOf(
                getString(R.string.product_action_edit),
                getString(R.string.product_action_restock),
                getString(R.string.product_action_delete)
            )
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(item.product.name)
            .setItems(options) { _, which ->
                if (hasImage) {
                    when (which) {
                        0 -> showFullImageDialog(item.product)
                        1 -> showCreateOrEditProductDialog(item.product)
                        2 -> showRestockDialog(item.product)
                        3 -> confirmDeleteProduct(item.product)
                    }
                } else {
                    when (which) {
                        0 -> showCreateOrEditProductDialog(item.product)
                        1 -> showRestockDialog(item.product)
                        2 -> confirmDeleteProduct(item.product)
                    }
                }
            }
            .show()
    }

    private fun showCreateOrEditProductDialog(existing: ProductEntity?) {
        val dialogBinding = DialogProductBinding.inflate(LayoutInflater.from(this))
        val originalImagePath = existing?.imagePath.orEmpty()
        var currentImagePath = originalImagePath
        val newlyCapturedPaths = mutableListOf<String>()
        var didSave = false

        fun renderImagePreview(path: String) {
            val bitmap = ImageStorageHelper.decodeSampledBitmap(path, 300)
            if (bitmap != null) {
                dialogBinding.ivProductImagePreview.setPadding(0, 0, 0, 0)
                dialogBinding.ivProductImagePreview.scaleType = ImageView.ScaleType.CENTER_CROP
                ImageViewCompat.setImageTintList(dialogBinding.ivProductImagePreview, null)
                dialogBinding.ivProductImagePreview.setImageBitmap(bitmap)
                dialogBinding.btnRemovePhoto.visibility = View.VISIBLE
            } else {
                val pad = (22 * resources.displayMetrics.density).toInt()
                dialogBinding.ivProductImagePreview.setPadding(pad, pad, pad, pad)
                dialogBinding.ivProductImagePreview.scaleType = ImageView.ScaleType.CENTER_INSIDE
                dialogBinding.ivProductImagePreview.setImageResource(R.drawable.ic_inventory)
                ImageViewCompat.setImageTintList(
                    dialogBinding.ivProductImagePreview,
                    ColorStateList.valueOf(ContextCompat.getColor(this, R.color.text_secondary))
                )
                dialogBinding.btnRemovePhoto.visibility = View.GONE
            }
        }

        activePhotoCallback = { savedPath ->
            if (currentImagePath.isNotBlank() && currentImagePath != originalImagePath) {
                ImageStorageHelper.deleteImageQuietly(currentImagePath)
            }
            currentImagePath = savedPath
            newlyCapturedPaths.add(savedPath)
            renderImagePreview(savedPath)
        }

        renderImagePreview(currentImagePath)

        dialogBinding.btnTakePhoto.setOnClickListener {
            requestCameraAndTakePhoto()
        }

        dialogBinding.btnPickGallery.setOnClickListener {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        dialogBinding.btnRemovePhoto.setOnClickListener {
            if (currentImagePath.isNotBlank() && currentImagePath != originalImagePath) {
                ImageStorageHelper.deleteImageQuietly(currentImagePath)
            }
            currentImagePath = ""
            renderImagePreview("")
        }

        if (existing != null) {
            dialogBinding.etProductName.setText(existing.name)
            dialogBinding.tilProductQty.hint = getString(R.string.hint_product_qty_remaining)
            dialogBinding.etProductQty.setText(existing.remainingQuantity.toString())
            dialogBinding.etCostPrice.setText(existing.costPrice.toString())
            dialogBinding.etSellingPrice.setText(existing.sellingPrice.toString())
        }

        val updatePreview = {
            val cost = CurrencyFormatter.parseLong(
                dialogBinding.etCostPrice.text?.toString().orEmpty()
            ) ?: 0L
            val sell = CurrencyFormatter.parseLong(
                dialogBinding.etSellingPrice.text?.toString().orEmpty()
            ) ?: 0L
            val profit = sell - cost
            dialogBinding.tvUnitProfitPreview.text =
                getString(R.string.preview_unit_profit, CurrencyFormatter.format(profit))
            val colorRes = if (profit >= 0) R.color.profit_green else R.color.danger_red
            dialogBinding.tvUnitProfitPreview.setTextColor(ContextCompat.getColor(this, colorRes))
        }
        updatePreview()
        dialogBinding.etProductName.doAfterTextChanged {
            dialogBinding.tilProductName.error = null
        }
        dialogBinding.etCostPrice.doAfterTextChanged { updatePreview() }
        dialogBinding.etSellingPrice.doAfterTextChanged { updatePreview() }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(
                if (existing == null) R.string.dialog_add_product_title
                else R.string.dialog_edit_product_title
            )
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(
                if (existing == null) R.string.btn_add_product_confirm
                else R.string.action_save_changes,
                null
            )
            .create()

        dialog.setOnDismissListener {
            activePhotoCallback = null
            if (!didSave) {
                newlyCapturedPaths.forEach { path ->
                    if (path != originalImagePath) {
                        ImageStorageHelper.deleteImageQuietly(path)
                    }
                }
            }
        }

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.etProductName.text?.toString().orEmpty().trim()
                val qty = dialogBinding.etProductQty.text?.toString()?.trim()?.toIntOrNull()
                val cost = CurrencyFormatter.parseLong(
                    dialogBinding.etCostPrice.text?.toString().orEmpty()
                )
                val sell = CurrencyFormatter.parseLong(
                    dialogBinding.etSellingPrice.text?.toString().orEmpty()
                )

                var valid = true
                if (name.isEmpty()) {
                    dialogBinding.tilProductName.error =
                        getString(R.string.error_product_name_required)
                    valid = false
                } else if (viewModel.isDuplicateProductName(name, existing?.id)) {
                    dialogBinding.tilProductName.error =
                        getString(R.string.error_product_name_duplicate)
                    valid = false
                } else {
                    dialogBinding.tilProductName.error = null
                }

                if (qty == null || qty < 0) {
                    dialogBinding.tilProductQty.error =
                        getString(R.string.error_qty_non_negative)
                    valid = false
                } else {
                    dialogBinding.tilProductQty.error = null
                }

                if (cost == null || cost < 0) {
                    dialogBinding.tilCostPrice.error =
                        getString(R.string.error_invalid_cost_price)
                    valid = false
                } else {
                    dialogBinding.tilCostPrice.error = null
                }

                if (sell == null || sell < 0) {
                    dialogBinding.tilSellingPrice.error =
                        getString(R.string.error_invalid_selling_price)
                    valid = false
                } else {
                    dialogBinding.tilSellingPrice.error = null
                }

                if (!valid || qty == null || cost == null || sell == null) return@setOnClickListener

                didSave = true
                if (existing == null) {
                    viewModel.createProduct(name, qty, cost, sell, currentImagePath)
                } else {
                    viewModel.updateProduct(
                        existing,
                        name,
                        qty,
                        cost,
                        sell,
                        currentImagePath
                    )
                }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showRestockDialog(product: ProductEntity) {
        val dialogBinding = DialogRestockBinding.inflate(LayoutInflater.from(this))
        dialogBinding.tvRestockInfo.text =
            getString(R.string.restock_info, product.name, product.remainingQuantity)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.dialog_restock_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.btn_restock_confirm, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val added = dialogBinding.etRestockQty.text?.toString()?.trim()?.toIntOrNull()
                if (added == null || added <= 0) {
                    dialogBinding.tilRestockQty.error = getString(R.string.error_restock_qty)
                    return@setOnClickListener
                }
                dialogBinding.tilRestockQty.error = null
                viewModel.restockProduct(product, added)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun confirmDeleteProduct(product: ProductEntity) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.dialog_delete_product_title, product.name))
            .setMessage(R.string.dialog_delete_product_msg)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                viewModel.deleteProduct(product)
            }
            .show()
    }

    companion object {
        const val EXTRA_STORE_ID = "extra_store_id"
        private const val MENU_SEARCH = 100
    }
}
