package com.itdam.app.di

import com.itdam.app.navigation.SignupStageHolder
import org.koin.core.module.Module
import org.koin.dsl.module

/** androidApp 쪽 등록 목록, 화면이 생기면 ViewModel과 저장소를 여기에 등록 */
internal val appModule: Module =
    module {
        // 시작 화면과 debug 화면이 같은 값을 보도록 하나만 생성
        single { SignupStageHolder() }
    }
