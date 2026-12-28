package com.itdam.app.feature.visit

import com.itdam.app.domain.model.VisitDisease
import com.itdam.app.domain.model.VisitSchedule
import com.itdam.app.domain.rule.canSaveVisitSchedule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * 03-02 진료 일정 입력 화면 상태, 달력 시트 · 시간 칩 · 준비할 것 시트 · 나가기 확인 팝업 · 삭제 확인 팝업도 이 화면의 상태로 둠
 * [isEditing]이면 수정 상태이고 [savedSchedule]은 불러온 저장 값, 이미 삭제된 일정이면 [isMissingDialogOpen]으로 안내 팝업을 띄움
 */
internal data class VisitScheduleInputUiState(
    val today: LocalDate,
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadFailed: Boolean = false,
    val savedSchedule: VisitSchedule? = null,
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
    val isDeleteDialogOpen: Boolean = false,
    val isMissingDialogOpen: Boolean = false,
    val isSaving: Boolean = false,
) {
    /** 저장하지 않은 입력이 있는지, 새 일정은 하나라도 입력했으면 참이고 수정 상태는 저장 값과 다르면 참 */
    val hasUnsavedChanges: Boolean
        get() {
            val saved = savedSchedule ?: return !isEditing && hasInput
            return hospitalText != saved.hospitalText || date != saved.date || time != saved.time ||
                disease != saved.disease || customDiseaseName != saved.customDiseaseName.orEmpty() ||
                prepNote != saved.prepNote.orEmpty()
        }

    private val hasInput: Boolean
        get() =
            hospitalText.isNotEmpty() || date != null || time != null || disease != null ||
                customDiseaseName.isNotEmpty() || prepNote.isNotEmpty()

    /** 병명 칸을 보일지, 그 밖의 진료를 골랐을 때만 */
    val showsCustomDiseaseName: Boolean
        get() = disease == VisitDisease.OTHER

    /** 확인 팝업이 하나라도 열려 있는지, 버튼을 거의 동시에 눌러도 팝업이 뜬 채 저장되지 않게 하는 데 씀 */
    val isAnyDialogOpen: Boolean
        get() = isLeaveDialogOpen || isDeleteDialogOpen

    /** [일정 저장] 활성 여부, 병원 또는 진료과와 방문일을 채웠고 불러오는 중 · 저장 중이 아닐 때 */
    val canSave: Boolean
        get() = canSaveVisitSchedule(hospitalText = hospitalText, date = date, today = today) && !isLoading && !isSaving

    /** 지금 칸의 값으로 만든 일정, 방문일이 없으면 null */
    fun toSchedule(): VisitSchedule? =
        date?.let {
            VisitSchedule(
                hospitalText = hospitalText,
                date = it,
                time = time,
                disease = disease,
                customDiseaseName = customDiseaseName,
                prepNote = prepNote,
            )
        }
}

/** 03-02 진료 일정 입력 화면에 한 번만 전하는 일 */
internal sealed interface VisitScheduleInputEvent {
    /** 새 일정을 저장함, [isToday]는 저장한 방문일이 오늘인지 */
    data class Created(
        val visitId: String,
        val isToday: Boolean,
    ) : VisitScheduleInputEvent

    /** 수정 상태에서 고친 값을 저장함 */
    data object Updated : VisitScheduleInputEvent

    /** 수정 상태에서 일정을 지움 */
    data object Deleted : VisitScheduleInputEvent

    /** 고른 방문일이 지나 저장이 거절됨, 방문일을 비우고 다시 고르라는 토스트 표시 */
    data object DatePassed : VisitScheduleInputEvent

    /** 저장이나 삭제에 실패해 이 화면에 머물고 "저장하지 못했어요" 토스트 표시 */
    data object SaveFailed : VisitScheduleInputEvent
}
