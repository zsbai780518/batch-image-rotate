package com.rotate.batchimage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream

object ImageRotateUtil {
    private const val TAG = "ImageRotate"

    fun rotateImage(
        context: Context,
        inputUri: Uri,
        outputFile: File,
        rotationAngle: Int
    ): Result {
        Log.d(TAG, "========== 开始旋转 ==========")
        Log.d(TAG, "输入：$inputUri")
        Log.d(TAG, "输出：${outputFile.absolutePath}")
        Log.d(TAG, "角度：$rotationAngle")
        
        try {
            // 步骤 1: 检查文件是否存在
            Log.d(TAG, "步骤 1: 检查文件")
            val inputStream = context.contentResolver.openInputStream(inputUri)
            if (inputStream == null) {
                Log.e(TAG, "错误：无法打开输入流")
                return Result(false, "无法打开图片文件")
            }
            Log.d(TAG, "输入流打开成功")
            
            // 步骤 2: 解码图片
            Log.d(TAG, "步骤 2: 解码图片")
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (originalBitmap == null) {
                Log.e(TAG, "错误：解码返回 null")
                return Result(false, "图片解码失败")
            }
            Log.d(TAG, "解码成功，尺寸：${originalBitmap.width}x${originalBitmap.height}")
            
            // 步骤 3: 创建旋转矩阵
            Log.d(TAG, "步骤 3: 创建旋转矩阵，角度=$rotationAngle")
            val matrix = Matrix()
            matrix.postRotate(rotationAngle.toFloat())
            
            // 步骤 4: 创建旋转后的 bitmap
            Log.d(TAG, "步骤 4: 创建旋转 bitmap")
            val rotatedBitmap = Bitmap.createBitmap(
                originalBitmap,
                0,
                0,
                originalBitmap.width,
                originalBitmap.height,
                matrix,
                true
            )
            originalBitmap.recycle()
            Log.d(TAG, "旋转成功，新尺寸：${rotatedBitmap.width}x${rotatedBitmap.height}")
            
            // 步骤 5: 保存文件
            Log.d(TAG, "步骤 5: 保存文件到 ${outputFile.absolutePath}")
            
            // 确保父目录存在
            val parentDir = outputFile.parentFile
            if (parentDir != null && !parentDir.exists()) {
                Log.d(TAG, "创建目录：${parentDir.absolutePath}")
                parentDir.mkdirs()
            }
            
            val outputStream = FileOutputStream(outputFile)
            val compressSuccess = rotatedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.flush()
            outputStream.close()
            rotatedBitmap.recycle()
            
            // 检查文件
            val fileExists = outputFile.exists()
            val fileSize = if (fileExists) outputFile.length() else 0
            Log.d(TAG, "保存结果：存在=$fileExists, 大小=$fileSize 字节，压缩=$compressSuccess")
            
            if (!fileExists) {
                Log.e(TAG, "错误：文件创建失败")
                return Result(false, "文件创建失败")
            }
            
            if (fileSize == 0L) {
                Log.e(TAG, "错误：文件大小为 0")
                return Result(false, "文件大小为 0")
            }
            
            Log.d(TAG, "========== 旋转完成 ==========")
            return Result(true, "成功：${fileSize / 1024}KB")
            
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "错误：内存不足", e)
            return Result(false, "内存不足：${e.message}")
        } catch (e: SecurityException) {
            Log.e(TAG, "错误：权限拒绝", e)
            return Result(false, "权限拒绝：${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "错误：未知异常", e)
            return Result(false, "${e.javaClass.simpleName}: ${e.message}")
        }
    }
}

data class Result(
    val success: Boolean,
    val message: String
)
