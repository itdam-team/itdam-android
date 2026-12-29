package com.itdam.app.feature.medication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.itdam.app.R
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamDialogBox
import com.itdam.app.designsystem.component.ItdamDialogWindow
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.theme.ItdamTheme

/** 약 이름 왼쪽의 작은 약 사진, 사진이 없거나 받지 못했으면 기본 알약 아이콘 */
@Composable
internal fun MedicationThumbnail(
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    MedicationPhoto(imageUrl = imageUrl, modifier = modifier.size(ThumbnailSize))
}

/** 누르면 [MedicationImageDialog]로 크게 보이는 작은 약 사진, 기본 알약 아이콘일 때는 눌리지 않음 */
@Composable
internal fun EnlargeableMedicationThumbnail(
    imageUrl: String?,
    medicationName: String,
) {
    var isLoaded by remember(imageUrl) { mutableStateOf(false) }
    var isEnlarged by rememberSaveable { mutableStateOf(false) }
    MedicationPhoto(
        imageUrl = imageUrl,
        onLoadedChange = { isLoaded = it },
        modifier =
            Modifier
                .then(
                    if (isLoaded) {
                        Modifier
                            .contentPressClickable(onClick = { isEnlarged = true })
                            .semantics { contentDescription = "$medicationName $ENLARGE_DESCRIPTION" }
                    } else {
                        Modifier
                    },
                )
                // 누르기 표시가 안쪽 내용의 크기를 따르므로 크기는 그 안에서 정함
                .size(ThumbnailSize),
    )
    if (isEnlarged && imageUrl != null) {
        MedicationImageDialog(imageUrl = imageUrl, medicationName = medicationName, onDismiss = { isEnlarged = false })
    }
}

/** 04-02 · 04-05에서 약 사진을 크게 본 팝업, 사진과 약 이름만 표시 */
@Composable
private fun MedicationImageDialog(
    imageUrl: String,
    medicationName: String,
    onDismiss: () -> Unit,
) {
    ItdamDialogWindow(onDismiss = onDismiss) {
        MedicationImageDialogContent(imageUrl = imageUrl, medicationName = medicationName, onDismiss = onDismiss)
    }
}

@Composable
private fun MedicationImageDialogContent(
    imageUrl: String?,
    medicationName: String,
    onDismiss: () -> Unit,
) {
    ItdamDialogBox(buttons = { ItdamButton(text = CLOSE, onClick = onDismiss, modifier = Modifier.fillMaxWidth()) }) {
        Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.lg)) {
            MedicationPhoto(
                imageUrl = imageUrl,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO),
            )
            Text(
                text = medicationName,
                style = ItdamTheme.typography.semiBold16,
                color = ItdamTheme.colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** 약 사진, 받는 동안과 받지 못했을 때는 기본 알약 아이콘 */
@Composable
private fun MedicationPhoto(
    imageUrl: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onLoadedChange: (Boolean) -> Unit = {},
) {
    var isLoaded by remember(imageUrl) { mutableStateOf(false) }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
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
                contentScale = contentScale,
                onState = {
                    isLoaded = it is AsyncImagePainter.State.Success
                    onLoadedChange(isLoaded)
                },
                modifier = Modifier.matchParentSize().clip(RoundedCornerShape(ItdamTheme.radius.xs)),
            )
        }
    }
}

// High fi 사진 자리의 너비 41을 맞추고, 높이는 가로로 긴 약 사진이 잘리지 않는 비율이면서 기본 아이콘이 들어가는 값
private val ThumbnailSize = DpSize(width = 40.dp, height = 24.dp)
private val DefaultIconSize = 24.dp

/** 크게 볼 때의 가로 ÷ 세로, 식품의약품안전처 약 사진(1300 × 709)의 비율 */
private const val PHOTO_RATIO = 1300f / 709f
private const val CLOSE = "닫기"
private const val ENLARGE_DESCRIPTION = "사진 크게 보기"

@ComponentPreviews
@Composable
private fun MedicationImageDialogPreview() {
    ComponentPreviewSurface {
        MedicationImageDialogContent(imageUrl = null, medicationName = "가상약A정100밀리그램(가상성분수화물)", onDismiss = {})
    }
}

@ComponentPreviews
@Composable
private fun MedicationThumbnailPreview() {
    ComponentPreviewSurface { MedicationThumbnail(imageUrl = null) }
}
