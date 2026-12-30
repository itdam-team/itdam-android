package com.itdam.app.domain.rule

import com.itdam.app.core.result.ApiResult
import com.itdam.app.core.result.isNotFound
import com.itdam.app.core.result.mayHaveBeenSaved
import com.itdam.app.domain.model.MedicationBundle
import com.itdam.app.domain.model.MedicationBundleInput
import com.itdam.app.domain.model.MedicationInput
import com.itdam.app.domain.repository.MedicationBundleRepository

/**
 * 04-05에서 새 약 묶음 등록, 저장에 실패한 뒤 다시 저장해도 같은 묶음이 두 개 생기지 않게 함
 * 화면을 열 때마다 하나씩 만들어 그 화면에서 실패한 등록만 기억, 다른 화면의 등록까지 이어지면 다른 약 묶음을 덮을 수 있음
 *
 * @param unconfirmedInput 적던 내용을 이어서 등록할 때, 앱이 꺼지기 전에 [onUnconfirmedChange]로 받아 둔 등록
 * @param onUnconfirmedChange 서버에 저장됐는지 아직 알 수 없는 등록이 생기거나 없어질 때, 보내기 직전에 불러 응답 전에 앱이 꺼져도 남길 수 있음
 */
public class MedicationBundleRegistrar(
    private val repository: MedicationBundleRepository,
    unconfirmedInput: MedicationBundleInput? = null,
    private val onUnconfirmedChange: (MedicationBundleInput?) -> Unit = {},
) {
    // 서버에 저장됐는지 알 수 없는 채로 실패한 등록
    private var unconfirmed: MedicationBundleInput? = unconfirmedInput

    // 실패한 줄 알았으나 서버에 저장돼 있던 묶음
    private var alreadySaved: MedicationBundle? = null

    /**
     * 새 묶음 등록, 앞에서 실패한 등록이 서버에 있으면 새로 만들지 않고 그 묶음을 [input]으로 고침
     * 앞의 등록이 있는지 확인하지 못하면 보내지 않고 실패로 둠
     */
    public suspend fun register(input: MedicationBundleInput): ApiResult<MedicationBundle> {
        unconfirmed?.let { attempt ->
            when (val bundles = repository.getBundles()) {
                is ApiResult.Success -> {
                    unconfirmed = null
                    val saved = bundles.data.lastOrNull { it.isSavedFrom(attempt) }
                    if (saved != null && saved.isSavedFrom(input)) return ApiResult.Success(saved)
                    alreadySaved = saved
                }

                is ApiResult.ServerError -> {
                    return bundles
                }

                is ApiResult.NetworkError -> {
                    return bundles
                }

                is ApiResult.UnknownError -> {
                    return bundles
                }
            }
        }
        alreadySaved?.let { saved ->
            val updated = repository.updateBundle(saved.id, input.withIdsOf(saved))
            if (!updated.isNotFound) return updated
            // 그사이 다른 기기에서 지웠으면 새로 등록
            alreadySaved = null
        }
        onUnconfirmedChange(input)
        return repository.createBundle(input).also { result ->
            if (result.mayHaveBeenSaved) unconfirmed = input else onUnconfirmedChange(null)
        }
    }
}

/** [input]을 저장한 묶음인지, 필요할 때 먹는 약만 든 묶음은 서버가 알림을 끄고 저장함 */
internal fun MedicationBundle.isSavedFrom(input: MedicationBundleInput): Boolean =
    name == input.name &&
        startDate == input.startDate &&
        isNotificationEnabled == (input.isNotificationEnabled && asksMedicationNotification(input.medications)) &&
        medications.map { it.toInput().forComparison() } == input.medications.map { it.forComparison() }

/** 저장된 약의 id를 붙임, 그대로인 약부터 짝짓고 고친 약은 남은 약과 순서대로 짝지어 지난 날짜에 같은 약이 두 번 나오지 않게 함 */
private fun MedicationBundleInput.withIdsOf(saved: MedicationBundle): MedicationBundleInput {
    val remaining = saved.medications.toMutableList()
    val unchangedIds =
        medications.map { medication ->
            val same = remaining.find { it.toInput().forComparison() == medication.forComparison() }
            same?.also { remaining.remove(it) }?.id
        }
    return copy(
        medications =
            medications.mapIndexed { index, medication ->
                medication.copy(id = unchangedIds[index] ?: remaining.removeFirstOrNull()?.id)
            },
    )
}

// 사진 주소는 서버가 따로 찾아 저장해 보낸 값과 다를 수 있음
private fun MedicationInput.forComparison(): MedicationInput = copy(id = null, imageUrl = null)
