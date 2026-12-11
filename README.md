# itdam-android

잇담 — 환자 본인이 복약·진료 기록과 건강 카드를 관리하는 앱입니다.
화면은 Android 네이티브 Jetpack Compose로 만들고, 공유 로직만 Kotlin Multiplatform(KMP)으로 둡니다.

## 📌 모듈 구조

| 모듈 | 내용 |
|------|------|
| [`androidApp`](./androidApp) | Android 앱. Jetpack Compose(Material3) 화면, Navigation Compose 화면 이동, 테마, `ItdamApplication`(Koin 시작·`AppConfig` 주입) |
| [`sharedLogic`](./sharedLogic) | KMP 공유 로직. 화면 코드는 두지 않음. `com.itdam.app.core.*` — `network` / `error` / `result` / `auth` / `time` / `config` / `di` |
| [`iosApp`](./iosApp) | iOS 앱 진입점(SwiftUI). 지금은 `SharedLogic` 프레임워크만 연결한 최소 화면 |

- `sharedLogic`의 HTTP 엔진은 Android가 OkHttp, iOS가 Darwin입니다.
- 네트워크 로그는 debug 빌드에서만, URL과 헤더까지만 남깁니다. 요청·응답 본문에는 건강정보가 들어가므로 로그로 남기지 않습니다.
- 화면 번호(01-01 ~ 06-04)는 화면정의서 기준이며 `androidApp`의 `navigation/Routes.kt`에 모여 있습니다.
- 지금 화면은 모두 화면 번호·이름과 이동 버튼만 있는 임시 화면입니다. 화면 초안이 나오면 한 장씩 교체합니다.
- **iOS는 2027.01 이후 재정리가 필요합니다.** 현재 `iosApp`은 빈 화면만 있고 Xcode 빌드는 확인하지 않았습니다.

## 📌 빌드 · 테스트

Android 빌드에는 `androidApp/google-services.json`이 필요합니다(커밋 제외). release 서명은 루트 `keystore.properties`(커밋 제외, 형식은 `keystore.properties.example`)를 읽습니다.

- Android debug 빌드: `./gradlew :androidApp:assembleDebug`
- 공유 로직 테스트: `./gradlew :sharedLogic:testAndroidHostTest`
- Android 단위 테스트: `./gradlew :androidApp:testDebugUnitTest`
- iOS 컴파일 확인: `./gradlew :sharedLogic:compileKotlinIosSimulatorArm64`
- iOS: Xcode에서 [`iosApp`](./iosApp)을 열어 실행

빌드 타입별 설정값(`BuildConfig`)

| 값 | debug | release |
|------|------|------|
| `BASE_URL` | `https://example.invalid/` (임시) | `https://example.invalid/` (임시) |
| `USE_MOCK` | `true` | `false` |

debug 빌드에서는 임시 화면 맨 아래의 "DEBUG · 가입 단계 바꾸기"로 가입 단계(로그인 전 / 동의 전 / 기본 정보 전 / 가입 완료)를 바꿔, 시작 화면이 고르는 첫 화면을 확인할 수 있습니다. 가입 단계는 앱이 켜져 있는 동안만 유지됩니다.

---
## 📌 브랜치 전략

| 브랜치 | 용도 | 병합 대상 |
|--------|------|------|
| `main` | 앱스토어 출시용 | — |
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
