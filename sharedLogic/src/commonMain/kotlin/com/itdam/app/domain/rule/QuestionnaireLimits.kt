package com.itdam.app.domain.rule

/** 문진에서 적는 칸의 최대 글자 수, 서버가 받는 길이와 같음 */
public object QuestionnaireLimits {
    /** 01-05 직접 입력한 병명 */
    public const val DISEASE_NAME_MAX_LENGTH: Int = 50

    /** 01-06 진단받은 병원, 01-09 입원 병원 */
    public const val HOSPITAL_NAME_MAX_LENGTH: Int = 100

    /** 01-07 약 이름 */
    public const val DRUG_NAME_MAX_LENGTH: Int = 100

    /** 01-07 증상 */
    public const val SYMPTOM_MAX_LENGTH: Int = 500

    /** 01-08 수술 이름 */
    public const val SURGERY_NAME_MAX_LENGTH: Int = 100

    /** 01-09 입원 이유 */
    public const val HOSPITALIZATION_REASON_MAX_LENGTH: Int = 200

    /** 01-10 의료기구 종류 */
    public const val DEVICE_TYPE_MAX_LENGTH: Int = 50

    /** 01-10 비고 */
    public const val DEVICE_NOTE_MAX_LENGTH: Int = 200
}
