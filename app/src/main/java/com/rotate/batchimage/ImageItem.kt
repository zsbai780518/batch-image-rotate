package com.rotate.batchimage

import android.net.Uri

data class ImageItem(
    val uri: Uri,
    val fileName: String,
    val originalPath: String? = null,
    var isSelected: Boolean = false
)
