package com.itdam.app.data.remote

import com.itdam.app.core.error.ApiError
import com.itdam.app.core.network.AppJson
import com.itdam.app.domain.model.SignupStage
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonPrimitive

/** 가입을 마치지 않았는데 기능을 쓴 경우 */
private const val SIGNUP_INCOMPLETE = "SIGNUP_INCOMPLETE"

/** 동의하기 전에 기본 정보를 저장한 경우 */
private const val SIGNUP_STEP_MISMATCH = "SIGNUP_STEP_MISMATCH"
private const val SIGNUP_STEP_KEY = "signup_step"

/** 서버 오류 본문이 가입 단계 때문에 거절된 것이면 진행해야 할 가입 단계, 아니면 null */
internal fun readSignupStageMismatch(errorBody: String): SignupStage? {
    val error =
        try {
            AppJson.decodeFromString(ApiError.serializer(), errorBody)
        } catch (_: SerializationException) {
            return null
        }
    return when (error.code) {
        SIGNUP_INCOMPLETE -> {
            val step = (error.details[SIGNUP_STEP_KEY] as? JsonPrimitive)?.content
            SignupStepDto.entries
                .firstOrNull { it.name == step }
                ?.toSignupStage()
                ?.takeIf { it != SignupStage.COMPLETED }
        }

        SIGNUP_STEP_MISMATCH -> {
            SignupStage.CONSENT_PENDING
        }

        else -> {
            null
        }
    }
}
