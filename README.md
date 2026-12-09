# TodoAPP · 할 일 (안드로이드)

날짜별로 할 일을 적고 체크하는 안드로이드 앱입니다. 홈 화면의 한 달 달력에서 날짜마다 카테고리 색 동그라미로 끝낸 일과 남은 일을 한눈에 보고, 날짜를 누르면 그날 할 일이 아래에 카테고리별로 묶여 나옵니다. 할 일마다 알람, 인증 사진, 하위 할 일, 메모를 붙일 수 있고, 모든 데이터는 휴대폰 안(Room DB)에 저장됩니다.

## 기능

- **한 달 달력 홈**: 항상 6줄(42칸)이라 달을 넘겨도 높이가 같아요. 날짜마다 그날 할 일 수만큼 나뉜 동그라미가 카테고리 색으로 그려지고, 끝낸 일은 진하게, 남은 일은 옅게 보여요. 고른 날은 옅은 회색, 오늘은 굵은 숫자.
- **카테고리**: 직접 추가·삭제 (7가지 색). 홈 목록은 카테고리별로 묶여요.
- **옵션 시트** (할 일을 누르면): 알람 / 인증 사진 / 하위 할 일, 내일로 미루기 · 내일도 하기 · 날짜 옮기기 · 카테고리 바꾸기 · 중요 표시 · 메모 쓰기, 수정하기 · 삭제하기.
- **알람**: 둥근 시계를 끌어서(시 24칸 → 분 60칸) 고르거나 숫자를 직접 입력. 정한 시각에 알림이 와요.
- **인증 사진**: 카메라로 찍거나 앨범에서 골라 할 일 아래에 크게 보여 줘요.
- **하위 할 일**: 할 일 아래 작은 체크 목록과 "2/3" 개수 표시.
- **날짜 옮기기**: 한 달 달력에서 날짜를 누르면 바로 옮겨져요 (남은 할 일이 있는 날은 점 표시).
- **프로필 헤더** (시안 A): 날짜 / 프로필(이름) / 한 줄 소개.
- **지도** (가운데 메뉴): 우리나라 161개 시·군 경계 지도. 지역을 누르면 창이 열려 색(RGB 0~255)이나 사진으로 채우고 메모를 남겨요. 두 손가락으로 확대, 끌어서 이동. 경계 자료: 통계청 2018 시군구 경계([southkorea-maps](https://github.com/southkorea/southkorea-maps)).
- **하루 기록**: 기분 이모지(최근 쓴 것 + 8가지 묶음, 키보드로 아무 이모지나), 한 줄, 장소(지금 위치 또는 직접 적기). 달력 숫자 아래에 이모지가 보여요.
- **여행**: 이름·기간·색을 정해 만들면 달력에 색 띠가 생겨요. 여행 모아보기에서 준비할 일과 날짜별 기록을 한눈에 봐요.
- **설정**: 완료한 할 일 숨기기, 완료된 할 일 맨 밑으로 이동, 한 주의 시작, 의견 보내기(메일), 업데이트 내역.

## 두 가지 디자인 시안

빌드할 때 product flavor로 고르며, 서로 다른 앱으로 설치돼 한 폰에 나란히 비교할 수 있어요.

| flavor | 앱 이름 | 디자인 |
|---|---|---|
| `designA` | 할 일 A | 또렷한 카드형 (파란 헤더 + 흰 카드) |
| `designB` | 할 일 B | 따뜻한 하루 노트 (코랄·노랑, 줄 목록) |

## 기술 스택

- Kotlin, Jetpack Compose (Material 3, Compose BOM 2026.12.00)
- Room 2.8.5 (KSP), SharedPreferences
- AlarmManager + 알림, Photo Picker, FileProvider
- Android Gradle Plugin 9.5.3, Gradle 9.6.0, JDK 17
- minSdk 26 · targetSdk 36 · compileSdk 37.2

## 빌드

```
./gradlew assembleDesignADebug   # app/build/outputs/apk/designA/debug/app-designA-debug.apk
./gradlew assembleDesignBDebug   # app/build/outputs/apk/designB/debug/app-designB-debug.apk
```

`local.properties` (저장소에는 올리지 않아요)에 SDK 경로와 함께 의견 보내기 받는 주소를 적어 두세요.

```
sdk.dir=...
feedback.email=받을@메일.주소
```

비워 두면 의견 보내기를 눌렀을 때 메일 앱에서 받는 사람을 직접 적게 돼요.

## GitHub에서 빌드

`main`에 올리면 GitHub Actions가 두 시안의 APK를 빌드해 [Releases](../../releases)의 `v버전` 릴리스에 APK 파일로 올려요 (`.github/workflows/build.yml`). 같은 버전으로 다시 빌드하면 그 릴리스의 APK가 새 파일로 바뀌어요.

- 저장소 Secret `FEEDBACK_EMAIL`: 의견 보내기 받는 주소 (없으면 비워서 빌드)
- 저장소 Secret `DEBUG_KEYSTORE_BASE64`: PC의 `debug.keystore`를 base64로 바꾼 값. 넣어 두면 GitHub에서 만든 APK도 PC에서 빌드한 앱 위에 그대로 업데이트돼요. 없으면 매번 다른 키로 서명돼서 기존 앱을 지워야 설치돼요.

## 구조

```
app/src/main/java/com/example/todo/
├─ MainActivity.kt
├─ data/   할 일·카테고리·하위 할 일(Room), 설정, 알람, 사진 보관
└─ ui/     공통 화면(달력, 옵션 시트, 시계, 의견 보내기 …)
   ├─ a/   시안 A 홈·설정
   ├─ b/   시안 B 홈·설정
   └─ theme/ 색과 시안 구분
```
