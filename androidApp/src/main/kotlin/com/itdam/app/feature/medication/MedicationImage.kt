package com.itdam.app.feature.medication

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.theme.ItdamTheme

/** 약 이름 왼쪽의 작은 약 사진, 사진이 없거나 받지 못했으면 기본 알약 아이콘 */
@Composable
internal fun MedicationThumbnail(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    var isLoaded by remember(imageUrl) { mutableStateOf(false) }
    Box(modifier = modifier.size(ThumbnailSize), contentAlignment = Alignment.Center) {
        if (!isLoaded) {
            Icon(
                painter = painterResource(R.drawable.ic_pill_outline),
                contentDescription = null,
                tint = ItdamTheme.colors.iconSecondary,
                modifier = Modifier.size(DefaultIconSize),
            )
        }
        if (imageUrl != null) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { isLoaded = it is AsyncImagePainter.State.Success },
                modifier = Modifier.matchParentSize().clip(RoundedCornerShape(ItdamTheme.radius.xs)),
            )
        }
    }
}

// High fi 사진 자리의 너비 41을 맞추고, 높이는 가로로 긴 약 사진이 잘리지 않는 비율이면서 기본 아이콘이 들어가는 값
private val ThumbnailSize = DpSize(width = 40.dp, height = 24.dp)
private val DefaultIconSize = 24.dp

@ComponentPreviews
@Composable
private fun MedicationThumbnailPreview() {
    ComponentPreviewSurface { MedicationThumbnail(imageUrl = null) }
}
