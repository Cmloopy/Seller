package com.pro.naylaibaonhieu.product

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.pro.naylaibaonhieu.R
import com.pro.naylaibaonhieu.common.CurrencyFormatter
import com.pro.naylaibaonhieu.common.ImageStorageHelper
import com.pro.naylaibaonhieu.data.model.ProductWithStats
import com.pro.naylaibaonhieu.databinding.ItemProductBinding

class ProductAdapter(
    private val onClickProduct: (ProductWithStats) -> Unit,
    private val onClickRestock: (ProductWithStats) -> Unit,
    private val onClickImage: (ProductWithStats) -> Unit
) : ListAdapter<ProductWithStats, ProductAdapter.ProductViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ProductViewHolder(
        private val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ProductWithStats) {
            val product = item.product
            val context = binding.root.context

            val bitmap = ImageStorageHelper.decodeSampledBitmap(product.imagePath, 200)
            if (bitmap != null) {
                binding.ivProductThumb.setPadding(0, 0, 0, 0)
                binding.ivProductThumb.scaleType = ImageView.ScaleType.CENTER_CROP
                ImageViewCompat.setImageTintList(binding.ivProductThumb, null)
                binding.ivProductThumb.setImageBitmap(bitmap)
                binding.cardProductThumb.setOnClickListener { onClickImage(item) }
            } else {
                val pad = (14 * context.resources.displayMetrics.density).toInt()
                binding.ivProductThumb.setPadding(pad, pad, pad, pad)
                binding.ivProductThumb.scaleType = ImageView.ScaleType.CENTER_INSIDE
                binding.ivProductThumb.setImageResource(R.drawable.ic_inventory)
                ImageViewCompat.setImageTintList(
                    binding.ivProductThumb,
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.text_secondary))
                )
                binding.cardProductThumb.setOnClickListener { onClickProduct(item) }
            }

            binding.tvProductName.text = product.name

            binding.tvRemainingBadge.text =
                context.getString(R.string.product_remaining_badge, product.remainingQuantity)
            when {
                product.remainingQuantity <= 0 -> {
                    ViewCompat.setBackgroundTintList(
                        binding.tvRemainingBadge,
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.danger_red_bg))
                    )
                    binding.tvRemainingBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.danger_red)
                    )
                }
                product.remainingQuantity <= 5 -> {
                    ViewCompat.setBackgroundTintList(
                        binding.tvRemainingBadge,
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.warning_amber_bg))
                    )
                    binding.tvRemainingBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.warning_amber)
                    )
                }
                else -> {
                    ViewCompat.setBackgroundTintList(
                        binding.tvRemainingBadge,
                        ColorStateList.valueOf(ContextCompat.getColor(context, R.color.profit_green_bg))
                    )
                    binding.tvRemainingBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.profit_green)
                    )
                }
            }

            val unitProfitText = if (product.unitProfit >= 0) {
                "+${CurrencyFormatter.format(product.unitProfit)}"
            } else {
                CurrencyFormatter.format(product.unitProfit)
            }
            binding.tvProductPrices.text = context.getString(
                R.string.product_prices_format,
                CurrencyFormatter.format(product.costPrice),
                CurrencyFormatter.format(product.sellingPrice),
                unitProfitText
            )

            binding.tvProductSoldMeta.text = context.getString(
                R.string.product_sold_meta,
                item.soldQuantity,
                product.initialQuantity
            )
            binding.tvProductRevenueProfit.text = context.getString(
                R.string.product_rev_profit,
                CurrencyFormatter.format(item.totalRevenue),
                CurrencyFormatter.format(item.totalProfit)
            )

            binding.root.setOnClickListener { onClickProduct(item) }
            binding.btnRestock.setOnClickListener { onClickRestock(item) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<ProductWithStats>() {
        override fun areItemsTheSame(oldItem: ProductWithStats, newItem: ProductWithStats): Boolean {
            return oldItem.product.id == newItem.product.id
        }

        override fun areContentsTheSame(oldItem: ProductWithStats, newItem: ProductWithStats): Boolean {
            return oldItem == newItem
        }
    }
}
