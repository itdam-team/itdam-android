package com.itdam.app.feature.medication

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * 카메라로 찍은 사진을 똑바로 돌리고 보낼 크기의 JPEG로 줄임, 실패하면 null
 * [rotationDegrees]는 사진을 시계 방향으로 돌려야 하는 각도
 */
internal suspend fun encodeEnvelopeImage(
    bitmap: Bitmap,
    rotationDegrees: Int,
): EnvelopeImage? = encode { bitmap.scaledAndRotated(rotationDegrees) }

/** 앨범에서 고른 사진을 똑바로 돌리고 보낼 크기의 JPEG로 줄임, 열 수 없는 사진이면 null */
internal suspend fun encodeEnvelopeImage(
    context: Context,
    uri: Uri,
): EnvelopeImage? =
    encode {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(context, uri)
        } else {
            decodeWithBitmapFactory(context, uri)
        }
    }

private suspend fun encode(load: () -> Bitmap): EnvelopeImage? =
    withContext(Dispatchers.Default) {
        try {
            val output = ByteArrayOutputStream()
            load().compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            EnvelopeImage(output.toByteArray())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 깨진 사진이나 열 수 없는 형식, 읽지 못한 것으로 처리하고 사진 정보는 남기지 않음
            null
        }
    }

// 사진에 적힌 회전 정보까지 반영해 열어 줌
private fun decodeWithImageDecoder(
    context: Context,
    uri: Uri,
): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val scale = scaleFor(info.size.width, info.size.height)
        decoder.setTargetSize((info.size.width * scale).toAtLeastOne(), (info.size.height * scale).toAtLeastOne())
    }

private fun decodeWithBitmapFactory(
    context: Context,
    uri: Uri,
): Bitmap {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
    // 큰 사진을 그대로 열면 메모리가 모자랄 수 있어 줄일 크기보다 작아지지 않는 만큼 건너뛰며 읽음
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight) }
    val bitmap =
        resolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) } ?: error("사진을 열 수 없음")
    val rotationDegrees =
        resolver.openInputStream(uri).use { stream ->
            when (stream?.let { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }) {
                ExifInterface.ORIENTATION_ROTATE_90 -> QUARTER_TURN
                ExifInterface.ORIENTATION_ROTATE_180 -> QUARTER_TURN * 2
                ExifInterface.ORIENTATION_ROTATE_270 -> QUARTER_TURN * 3
                else -> 0
            }
        }
    return bitmap.scaledAndRotated(rotationDegrees)
}

private fun Bitmap.scaledAndRotated(rotationDegrees: Int): Bitmap {
    val scale = scaleFor(width, height)
    if (scale == 1f && rotationDegrees == 0) return this
    val matrix =
        Matrix().apply {
            postScale(scale, scale)
            postRotate(rotationDegrees.toFloat())
        }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

/** 긴 쪽이 [MAX_IMAGE_SIDE]를 넘으면 그 길이로 줄이는 비율, 작은 사진은 키우지 않음 */
internal fun scaleFor(
    width: Int,
    height: Int,
): Float = minOf(1f, MAX_IMAGE_SIDE.toFloat() / max(width, height))

/** 줄일 크기보다 작아지지 않는 가장 큰 2의 거듭제곱 */
internal fun sampleSizeFor(
    width: Int,
    height: Int,
): Int {
    var sampleSize = 1
    while (max(width, height) / (sampleSize * 2) >= MAX_IMAGE_SIDE) sampleSize *= 2
    return sampleSize
}

private fun Float.toAtLeastOne(): Int = toInt().coerceAtLeast(1)

// 임시 - 글자 읽기에 필요한 해상도 정해지면 교체, 명세의 최대 10MB를 넘지 않으면서 작은 글자가 남는 크기
internal const val MAX_IMAGE_SIDE = 2048
private const val JPEG_QUALITY = 90
private const val QUARTER_TURN = 90
