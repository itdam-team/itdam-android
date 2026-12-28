package com.itdam.app.feature.medication

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itdam.app.designsystem.component.ComponentPreviewSurface
import com.itdam.app.designsystem.component.ComponentPreviews
import com.itdam.app.designsystem.component.ItdamButton
import com.itdam.app.designsystem.component.ItdamDialog
import com.itdam.app.designsystem.component.ItdamDialogContent

/** 고치려고 했으나 이미 삭제돼 서버에 없는 것 */
internal enum class MissingMedication {
    BUNDLE,
    MEDICATION,
}

/** 04-02 · 04-05에서 이미 삭제된 약봉투나 약을 열거나 저장했을 때의 안내 팝업, 바깥을 누르거나 뒤로 가도 [확인]과 같음 */
@Composable
internal fun MissingMedicationDialog(
    missing: MissingMedication,
    onConfirm: () -> Unit,
) {
    ItdamDialog(onDismiss = onConfirm, title = missing.title) {
        ConfirmButton(onClick = onConfirm)
    }
}

@Composable
private fun ConfirmButton(onClick: () -> Unit) {
    ItdamButton(text = CONFIRM, onClick = onClick, modifier = Modifier.fillMaxWidth())
}

private val MissingMedication.title: String
    get() =
        when (this) {
            MissingMedication.BUNDLE -> MISSING_BUNDLE
            MissingMedication.MEDICATION -> MISSING_MEDICATION
        }

private const val CONFIRM = "확인"

// 임시 - 화면정의서에 문구 없음, 문구 확정되면 교체
private const val MISSING_BUNDLE = "이미 삭제된 약봉투예요"
private const val MISSING_MEDICATION = "이미 삭제된 약이에요"

@ComponentPreviews
@Composable
private fun MissingMedicationDialogPreview() {
    ComponentPreviewSurface {
        ItdamDialogContent(title = MISSING_BUNDLE, message = null) {
            ConfirmButton(onClick = {})
        }
    }
}
