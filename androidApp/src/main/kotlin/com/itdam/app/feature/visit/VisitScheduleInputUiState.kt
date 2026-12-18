package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.rule.canSaveVisitSchedule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** 03-02 진료 일정 입력 화면 상태, 달력 시트 · 시간 칩 · 준비할 것 시트 · 나가기 확인 팝업도 이 화면의 상태로 둠 */
internal data class VisitScheduleInputUiState(
    val today: LocalDate,
    val hospitalText: String = "",
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val disease: VisitDisease? = null,
    val customDiseaseName: String = "",
    val prepNote: String = "",
    val isCalendarOpen: Boolean = false,
    val isTimeChipsOpen: Boolean = false,
    val isPrepNoteSheetOpen: Boolean = false,
    val isLeaveDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 저장하지 않은 입력이 있는지, 하나라도 입력했으면 참 */
    val hasInput: Boolean
        get() =
            hospitalText.isNotEmpty() || date != null || time != null || disease != null ||
                customDiseaseName.isNotEmpty() || prepNote.isNotEmpty()

    /** 병명 칸을 보일지, 그 밖의 진료를 골랐을 때만 */
    val showsCustomDiseaseName: Boolean
        get() = disease == VisitDisease.OTHER

    /** [일정 저장] 활성 여부, 병원 또는 진료과와 방문일을 채웠고 저장 중이 아닐 때 */
    val canSave: Boolean
        get() = canSaveVisitSchedule(hospitalText = hospitalText, date = date, today = today) && !isSaving
}

/** 03-02 진료 일정 입력 화면에 한 번만 전하는 일 */
internal sealed interface VisitScheduleInputEvent {
    /** 새 일정을 저장함 */
    data class Created(
        val visitId: String,
    ) : VisitScheduleInputEvent

    /** 저장에 실패해 이 화면에 머물고 토스트 표시 */
    data object SaveFailed : VisitScheduleInputEvent
}
