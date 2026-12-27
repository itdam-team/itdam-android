package com.itdam.app.core.di

import org.koin.core.module.Module

/** 플랫폼마다 구현이 다른 것의 등록 목록, 지금은 암호화 저장소만 있음 */
internal expect fun platformModule(): Module
