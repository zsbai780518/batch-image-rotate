package com.rotate.batchimage

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.rotate.batchimage.databinding.ItemImageBinding

class ImageAdapter(
    private val onSelectionChanged: (ImageItem, Boolean) -> Unit
) : ListAdapter<ImageItem, ImageAdapter.ImageViewHolder>(ImageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemImageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        holder.bind(getItem(position), position)
    }

    fun clearSelection() {
        val currentList = currentList.map { it.copy(isSelected = false) }
        submitList(currentList)
    }

    inner class ImageViewHolder(
        private val binding: ItemImageBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ImageItem, position: Int) {
            binding.ivImage.apply {
                Glide.with(context)
                    .load(item.uri)
                    .centerCrop()
                    .into(this)
            }

            binding.cbSelected.apply {
                isChecked = item.isSelected
                setOnCheckedChangeListener { _, isChecked ->
                    onSelectionChanged(item, isChecked)
                }
            }

            binding.tvIndex.apply {
                text = (position + 1).toString()
                visibility = if (item.isSelected) android.view.View.VISIBLE else android.view.View.GONE
            }

            // 点击卡片切换选择状态
            binding.root.setOnClickListener {
                binding.cbSelected.isChecked = !binding.cbSelected.isChecked
            }
        }
    }

    class ImageDiffCallback : DiffUtil.ItemCallback<ImageItem>() {
        override fun areItemsTheSame(oldItem: ImageItem, newItem: ImageItem): Boolean {
            return oldItem.uri == newItem.uri
        }

        override fun areContentsTheSame(oldItem: ImageItem, newItem: ImageItem): Boolean {
            return oldItem == newItem
        }
    }
}
