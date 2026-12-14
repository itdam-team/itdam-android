# 잇담 - Android App
> 복약·진료 기록과 건강 카드를 한곳에서 관리하는 안드로이드 앱


### 📱 프로젝트 소개

**잇담**은 환자 본인이 복약·진료 기록을 남기고, 의료정보를 바탕으로 한 건강 카드를 관리하는 앱입니다. <br>
화면은 Android 네이티브 Jetpack Compose로 만들고, 공유 로직만 Kotlin Multiplatform(KMP)으로 구성했습니다.

---

### 🏗️ 모듈 구조

| 모듈 | 내용 |
|------|------|
| [`androidApp`](./androidApp) | Android 앱 - Jetpack Compose(Material3) 화면, Navigation Compose |
| [`sharedLogic`](./sharedLogic) | KMP 공유 로직 - 네트워크, 오류 처리, 인증, 시간 등 (화면 코드 없음) |
| [`iosApp`](./iosApp) | iOS 진입점(SwiftUI) - 현재는 공유 로직만 연결한 최소 화면 |

---

### ⚒️ 기술 스택

| 분류 | 기술 |
|------|------|
| **Language** | Kotlin |
| **UI** | Jetpack Compose, Material3 |
| **Navigation** | Navigation Compose (type-safe) |
| **Multiplatform** | Kotlin Multiplatform (공유 로직) |
| **Network** | Ktor, kotlinx.serialization |
| **DI** | Koin |
| **Async** | Kotlin Coroutines |
| **Push** | Firebase Cloud Messaging |
| **Lint** | ktlint |

---

### 🔧 빌드 · 테스트

Android 빌드에는 `androidApp/google-services.json`이 필요합니다(커밋 제외). 
release 서명은 루트 `keystore.properties`(커밋 제외, 형식은 `keystore.properties.example`)를 읽습니다.

- Android debug 빌드: `./gradlew :androidApp:assembleDebug`
- 공유 로직 테스트: `./gradlew :sharedLogic:testAndroidHostTest`
- Android 단위 테스트: `./gradlew :androidApp:testDebugUnitTest`
- iOS 컴파일 확인: `./gradlew :sharedLogic:compileKotlinIosSimulatorArm64`
- iOS: Xcode에서 [`iosApp`](./iosApp)을 열어 실행

---
## 📌 브랜치 전략

| 브랜치 | 용도 | 병합 대상 |
|--------|------|------|
| `main` | 앱스토어 출시용 | - |
| `release` | 출시 준비 | `main`, `develop` |
| `hotfix` | 배포 버전 버그 수정 | `main`, `develop` |
| `develop` | 개발 완료 | `release` |
| `feature` | 기능 개발 | `develop` |
| `fix` | 버그 수정 | `develop` |
| `refactor` | 코드 리팩토링 | `develop` |
| `chore` | 빌드, 패키지 등 기타 작업 | `develop` |

## 📌 커밋 컨벤션

| 태그 | 설명 |
|------|------|
| `feat` | 새로운 기능 추가 |
| `fix` | 버그 수정 |
| `chore` | 빌드, 패키지 등 기타 작업 |
| `refactor` | 코드 리팩토링 |
| `docs` | 문서 수정 |
| `test` | 테스트 코드 작성·수정|
