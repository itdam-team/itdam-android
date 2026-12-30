package com.itdam.app.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.itdam.app.R
import com.itdam.app.designsystem.component.FILL_REMAINING_WEIGHT
import com.itdam.app.designsystem.component.ItdamSettingCard
import com.itdam.app.designsystem.component.ItdamSettingDivider
import com.itdam.app.designsystem.component.ItdamToastHost
import com.itdam.app.designsystem.component.ItdamTopBar
import com.itdam.app.designsystem.component.contentPressClickable
import com.itdam.app.designsystem.component.showToast
import com.itdam.app.designsystem.theme.ItdamTheme
import com.itdam.app.domain.model.ConsentDocumentType
import com.itdam.app.feature.signup.TermsFullTextHost
import com.itdam.app.feature.signup.TermsFullTextViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/**
 * 06-01 더보기(환경설정), 기본 정보 · 공개 설정 · 알림 설정으로 가는 줄과 약관 · 문의 (High fi 더보기)
 * 동의 내역 · 철회는 갈 화면이 없어 줄을 두지 않음
 * [문의하기]는 받는 주소를 채운 메일 앱을 열고, 메일 앱이 없으면 주소를 토스트로 알려 줌
 * [footer]는 줄 아래에 붙이는 debug 버튼 자리
 */
@Composable
internal fun MoreScreen(
    onEditBasicInfo: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    termsViewModel: TermsFullTextViewModel = koinViewModel(),
) {
    val toastHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    MoreScreen(
        sections =
            moreSections(
                onEditBasicInfo = onEditBasicInfo,
                onOpenSharingSettings = onOpenSharingSettings,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onOpenFullText = termsViewModel::open,
                onContact = { if (!context.openMailApp()) scope.launch { toastHostState.showToast(NO_MAIL_APP) } },
            ),
        onBack = onBack,
        toastHostState = toastHostState,
        modifier = modifier,
        footer = footer,
    )

    TermsFullTextHost(viewModel = termsViewModel, toastHostState = toastHostState)
}

private fun moreSections(
    onEditBasicInfo: () -> Unit,
    onOpenSharingSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenFullText: (document: ConsentDocumentType, title: String) -> Unit,
    onContact: () -> Unit,
): List<MoreSection> =
    listOf(
        MoreSection(
            MY_INFO,
            listOf(MoreRow(EDIT_BASIC_INFO, onEditBasicInfo), MoreRow(HEALTH_CARD_SHARING, onOpenSharingSettings)),
        ),
        MoreSection(NOTIFICATION, listOf(MoreRow(NOTIFICATION_SETTINGS, onOpenNotificationSettings))),
        MoreSection(
            PERSONAL_INFO,
            listOf(
                MoreRow(TERMS_OF_SERVICE) { onOpenFullText(ConsentDocumentType.TERMS_OF_SERVICE, TERMS_OF_SERVICE) },
                MoreRow(PRIVACY_POLICY) { onOpenFullText(ConsentDocumentType.PRIVACY_POLICY, PRIVACY_POLICY) },
                MoreRow(HEALTH_INFORMATION) { onOpenFullText(ConsentDocumentType.HEALTH_INFORMATION, HEALTH_INFORMATION) },
            ),
        ),
        MoreSection(SUPPORT, listOf(MoreRow(CONTACT, onContact))),
    )

/** 제목이 붙은 줄 묶음 */
private class MoreSection(
    val title: String,
    val rows: List<MoreRow>,
)

private class MoreRow(
    val text: String,
    val onClick: () -> Unit,
)

@Composable
private fun MoreScreen(
    sections: List<MoreSection>,
    onBack: () -> Unit,
    toastHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        containerColor = ItdamTheme.colors.bgCanvas,
        topBar = { ItdamTopBar(title = TITLE, onBack = onBack) },
        snackbarHost = { ItdamToastHost(hostState = toastHostState) },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = ItdamTheme.spacing.xl,
                        top = ItdamTheme.spacing.md,
                        end = ItdamTheme.spacing.xl,
                        bottom = ItdamTheme.spacing.xl,
                    ),
            // High fi 묶음 사이 19를 xl로 맞춤
            verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.xl),
        ) {
            sections.forEach { section -> SectionCard(section) }
            footer()
        }
    }
}

@Composable
private fun SectionCard(section: MoreSection) {
    Column(verticalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.sm)) {
        Text(
            text = section.title,
            style = ItdamTheme.typography.medium14,
            color = ItdamTheme.colors.textTertiary,
            modifier = Modifier.semantics { heading() },
        )
        ItdamSettingCard {
            section.rows.forEachIndexed { index, row ->
                if (index > 0) ItdamSettingDivider()
                LinkRow(row)
            }
        }
    }
}

/** 이름과 오른쪽 끝 › 화살표, 줄 전체를 누름 */
@Composable
private fun LinkRow(row: MoreRow) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .contentPressClickable(onClick = row.onClick, touchPadding = PaddingValues(vertical = ItdamTheme.spacing.xl)),
        horizontalArrangement = Arrangement.spacedBy(ItdamTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = row.text,
            style = ItdamTheme.typography.medium16,
            color = ItdamTheme.colors.textPrimary,
            modifier = Modifier.weight(FILL_REMAINING_WEIGHT),
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = ItdamTheme.colors.iconDefault,
            modifier = Modifier.size(ArrowSize),
        )
    }
}

// 메일 앱만 받는 주소로 열어 다른 앱이 함께 뜨지 않게 함
private fun Context.openMailApp(): Boolean =
    try {
        startActivity(Intent(Intent.ACTION_SENDTO, "$MAIL_SCHEME$CONTACT_EMAIL".toUri()))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

private const val TITLE = "더보기"
private const val MY_INFO = "내 정보"
private const val EDIT_BASIC_INFO = "기본 정보 수정"
private const val HEALTH_CARD_SHARING = "건강 카드 공개 설정"
private const val NOTIFICATION = "알림"
private const val NOTIFICATION_SETTINGS = "알림 설정"
private const val PERSONAL_INFO = "개인 정보"
private const val TERMS_OF_SERVICE = "서비스 이용약관"
private const val PRIVACY_POLICY = "개인정보 처리방침"
private const val HEALTH_INFORMATION = "건강정보 수집·이용 안내"
private const val SUPPORT = "고객 센터"
private const val CONTACT = "문의하기"
private const val CONTACT_EMAIL = "itdam.2026@gmail.com"
private const val MAIL_SCHEME = "mailto:"

// 임시 - 메일 앱이 없을 때의 안내 문구 확정되면 교체
private const val NO_MAIL_APP = "메일 앱을 찾지 못했어요. ${CONTACT_EMAIL}으로 보내 주세요"

// High fi 화살표 칸, 줄 높이 64를 화살표 24와 위아래 xl로 맞춤
private val ArrowSize = 24.dp

private const val LARGE_FONT_SCALE = 2f

// ViewModel 없이 그려야 Preview에서도 보여, 줄만 넘겨 그림
@Composable
private fun MoreScreenPreviewContent() {
    ItdamTheme {
        MoreScreen(
            sections = moreSections({}, {}, {}, { _, _ -> }, {}),
            onBack = {},
            toastHostState = remember { SnackbarHostState() },
        )
    }
}

@Preview
@Composable
private fun MoreScreenPreview() {
    MoreScreenPreviewContent()
}

@Preview(fontScale = LARGE_FONT_SCALE)
@Composable
private fun MoreScreenLargeFontPreview() {
    MoreScreenPreviewContent()
}
