package com.itdam.app.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.itdam.app.designsystem.theme.ItdamTheme
import kotlin.math.ceil

/**
 * [content] 글자를 QR 그림으로 그림, 둘레 여백 없이 받은 크기를 채움
 * 점은 icon/default 색
 */
@Composable
internal fun ItdamQrCode(
    content: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    val matrix =
        remember(content) {
            QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, MINIMUM_MATRIX_SIZE, MINIMUM_MATRIX_SIZE, QrEncodeHints)
        }
    val dotColor = ItdamTheme.colors.iconDefault
    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val cell = size.minDimension / matrix.width
        // 칸 사이에 틈이 보이지 않도록 한 칸을 올림한 크기로 그림
        val cellSize = Size(ceil(cell), ceil(cell))
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) drawRect(color = dotColor, topLeft = Offset(x * cell, y * cell), size = cellSize)
            }
        }
    }
}

// 0을 주면 ZXing이 내용에 필요한 가장 작은 칸 수로 만듦
private const val MINIMUM_MATRIX_SIZE = 0

// 둘레 여백은 QR을 담는 상자의 안쪽 여백으로 둠
private val QrEncodeHints = mapOf(EncodeHintType.MARGIN to 0)

private const val PREVIEW_CONTENT = "https://itdam.example/r/preview"
private const val PREVIEW_DESCRIPTION = "QR"
private val PreviewSize = 120.dp

@ComponentPreviews
@Composable
private fun ItdamQrCodePreview() {
    ComponentPreviewSurface {
        ItdamQrCode(content = PREVIEW_CONTENT, description = PREVIEW_DESCRIPTION, modifier = Modifier.size(PreviewSize))
    }
}
