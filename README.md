# 잇담 - Android App
> 복약·진료 기록과 건강 카드를 한곳에서 관리하는 안드로이드 앱


### 📱 프로젝트 소개

**잇담**은 환자 본인이 복약·진료 기록을 남기고, 의료정보를 바탕으로 한 건강 카드를 관리하는 앱 <br>
화면은 Android 네이티브 Jetpack Compose, 공유 로직만 Kotlin Multiplatform(KMP)으로 구성 <br>
iOS 앱은 [itdam-ios](https://github.com/itdam-team/itdam-ios)에서 개발하고, 이 레포에서 배포한 공유 로직을 받아 사용

---

### 🏗️ 모듈 구조

| 모듈 | 내용 |
|------|------|
| [`androidApp`](./androidApp) | Android 앱 - Jetpack Compose(Material3) 화면, Navigation Compose |
| [`sharedLogic`](./sharedLogic) | KMP 공유 로직 - 네트워크, 오류 처리, 인증, 시간, 도메인 규칙 등 (화면 코드 없음), Android와 iOS가 함께 사용 |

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

Android 빌드에는 `androidApp/google-services.json` 필요(커밋 제외) <br>
release 서명은 루트 `keystore.properties`(커밋 제외, 형식은 `keystore.properties.example`) 사용

- Android debug 빌드: `./gradlew :androidApp:assembleDebug`
- 공유 로직 테스트: `./gradlew :sharedLogic:testAndroidHostTest`
- Android 단위 테스트: `./gradlew :androidApp:testDebugUnitTest`
- iOS 컴파일 확인: `./gradlew :sharedLogic:compileKotlinIosSimulatorArm64`
- iOS용 XCFramework 빌드: `./gradlew :sharedLogic:assembleSharedLogicReleaseXCFramework`

**mock 저장소와 서버 저장소**

앱의 요청 대상은 [배포 서버](https://itdam-server.vercel.app/docs), 서버 API가 아직 없는 기능은 가상 데이터를 쓰는 mock 저장소 사용 <br>
debug 앱은 기본으로 모든 기능에 mock 저장소, release 앱은 서버 저장소가 있는 기능부터 서버 사용 <br>
debug 앱에서 서버 저장소를 쓰려면 루트 `local.properties`에 아래 한 줄을 적고 다시 빌드

```properties
itdam.useMock=false
```

debug 앱의 가입 단계 바꾸기 화면은 mock 저장소일 때만 표시

**카카오 · Google 로그인 값**

서버 저장소를 쓰는 앱의 로그인에 필요, 루트 `local.properties`(커밋 제외)에 적고 다시 빌드 <br>
값이 없으면 debug 앱은 로그인만 실패하고, release 앱은 빌드 중단

```properties
itdam.kakaoNativeAppKey.debug=
itdam.kakaoNativeAppKey.release=
itdam.googleWebClientId=
```

- 카카오 네이티브 앱 키: 카카오 디벨로퍼스에서 debug · release 앱에 각각 등록한 키
- Google 웹 클라이언트 ID: Google Cloud의 OAuth 클라이언트 중 웹 애플리케이션 유형의 ID

---

### 🔄 공유 로직 작업 · 배포

[`sharedLogic`](./sharedLogic)이 Android와 iOS 공유 로직의 원본, iOS에서만 생긴 로직 문제도 이 레포에서 수정

**작업 순서**

1. 이슈를 만들어 `sharedLogic`을 수정하고 PR 생성
2. PR에서 iOS 컴파일을 자동으로 확인 ([`shared-ios-check.yml`](./.github/workflows/shared-ios-check.yml))
3. `develop`에 병합하면 새 버전을 자동으로 배포 ([`publish-shared.yml`](./.github/workflows/publish-shared.yml))
4. [Releases](https://github.com/itdam-team/itdam-android/releases)의 `shared-x.y.z` 본문에 있는 버전과 체크섬으로 itdam-ios에서 버전 올리기

테스트만 바뀐 PR은 배포 대상에서 제외

**버전 기준**

| 변경 | PR 라벨 | 예시 |
|------|------|------|
| 기능 추가, 내부 동작 수정 | - | `0.1.0` → `0.1.1` |
| 공개 함수·모델의 이름, 인자, 반환값 변경이나 삭제 | `shared-breaking` | `0.1.0` → `0.2.0` |

라벨은 병합하기 전에 붙여야 버전에 반영

**직접 배포할 때**

`1.0.0`으로 올리거나 Kotlin · 라이브러리 버전만 바뀐 경우에는 `develop`의 커밋에 `shared-x.y.z` 태그를 올려 배포 <br>
앱 버전 태그(`vX.Y.Z`)와는 별개의 번호

**iOS에서 로직이 먼저 필요할 때**

1. 이 레포에 로직만 다루는 이슈를 만들어 수정하고 `develop`에 병합
2. 배포된 버전을 itdam-ios에서 올린 뒤 iOS 화면 작업
3. Android 화면은 이후 별도 이슈로 진행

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
