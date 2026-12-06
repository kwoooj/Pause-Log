<div align="center">

# PauseLog

**읽다가 멈춘 문장, 그때의 생각**

같은 책이라도 사람마다 멈추는 문장이 다릅니다.<br />
PauseLog는 독서 중에 멈춘 페이지·구절·생각을 남기고, 같은 구절에서 멈춘 다른 독자의 생각을 이어 줍니다.

<sub>2026.06 · 2인 팀 · 팀장, 기획 · BE · FE</sub>

<br />

[주요 기능](#-주요-기능) · [담당 역할](#-담당-역할) · [트러블슈팅](#-트러블슈팅) · [기술](#-기술) · [팀](#-팀)

</div>

> [!NOTE]
> 데모는 실제 프론트엔드를 목업 API로 띄워 녹화했습니다. 책 표지는 알라딘의 실제 판본이고, 기록 속 문장은 저작권이 끝난 고전입니다. AI 리포트는 저장된 예시입니다.

## ✨ 주요 기능

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-02-reading-session.gif" width="100%" alt="타이머로 독서 세션을 시작하고 멈춘 페이지와 구절, 생각을 기록하는 화면" /><br />
      <b>읽는 중에 남기는 독서 세션</b><br />
      <sub>타이머를 멈추고 페이지·구절·생각을 남긴 뒤 다시 읽기로 돌아갑니다</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-03-pauselog-matches.gif" width="100%" alt="내 기록과 비슷한 위치에서 멈춘 다른 독자의 기록" /><br />
      <b>같은 구절에서 멈춘 사람들</b><br />
      <sub>인접한 페이지의 비슷한 구절을 기록한 독자의 생각을 이어 보여 줍니다</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-04-ai-report.gif" width="100%" alt="다 읽은 책의 기록을 정리한 AI 독서 리포트" /><br />
      <b>AI 독서 리포트</b><br />
      <sub>완독한 책의 기록으로 생각의 흐름과 자주 쓴 단어를 정리합니다</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-05-mypage.gif" width="100%" alt="독서 잔디와 실제 책등 사진으로 꽂힌 책장" /><br />
      <b>독서 잔디와 나의 책장</b><br />
      <sub>실제 책등 사진으로 꽂힌 책을 꺼내면 표지가 돌아 나오고, 그 책의 기록만 모입니다</sub>
    </td>
  </tr>
</table>

## 🙋 담당 역할

서비스를 기획하고, 독서 세션 · AI 리포트 · 인증을 백엔드부터 화면까지 구현했습니다.

| 영역 | 한 일 |
|---|---|
| **기획**<br /><sub>Product</sub> | "같은 문장에서 다른 사람은 무슨 생각을 했을까"에서 출발해 기록 → 매칭 → 리포트로 이어지는 사용자 흐름 설계 |
| **독서 세션**<br /><sub>FE · BE</sub> | 타이머 · 스톱워치 · 페이지만 기록 모드. 세션을 끝내지 않고 로그를 남긴 뒤 복귀하고, 종료 시 읽은 시간 · 페이지를 서재 진행 상태에 반영 |
| **AI 독서 리포트**<br /><sub>BE · Spring AI</sub> | Tool Calling으로 사용자 기록 조회, `PENDING → COMPLETED / FAILED` 상태 관리, 재발행 제한, 단어 빈도 서버 집계 |
| **인증**<br /><sub>BE · FE</sub> | JWT + HttpOnly Refresh Token 회전, 카카오 · 네이버 OAuth, 탈퇴 재인증, SMTP 비밀번호 재설정 |
| **검색 · 마이페이지 · 디자인**<br /><sub>FE · BE</sub> | 알라딘 도서 검색, 독서 스트릭 · 히트맵, 실제 책등 책장, 전체 화면 디자인 |

## 🔧 트러블슈팅

| | 문제 | 원인 | 해결 | 결과 |
|---|---|---|---|---|
| [01](#01-ai-호출의-401이-원인-없는-재시도-예외로만-보임) | AI 호출 실패가 `HttpRetryException`으로만 남음 | 요청 본문을 스트리밍하는 `HttpURLConnection` 경로가 401 본문을 읽지 못함 | HttpClient 5로 전송 구현 교체 | 재현 시 401 **오류 본문 보존** |
| [02](#02-느린-ai-생성을-요청에서-떼어-내고-재생성-조건을-둠) | 생성을 요청 안에서 기다리면 화면이 멈추고 재요청이 반복됨 | 모델 응답이 길고 실패할 수 있음 | `PENDING` 선저장 + 커밋 후 비동기 생성 | **202 즉시 응답**, 일 2회 제한 |

---

### 01. AI 호출의 401이 원인 없는 재시도 예외로만 보임

#### 문제 상황
AI 기능은 GMS(OpenAI 호환 API)를 호출합니다. 연동 중 호출이 실패하면 로그에 `HttpRetryException: cannot retry due to server authentication, in streaming mode`만 남고, 서버가 돌려준 오류 내용은 볼 수 없었습니다.

#### 원인
- JDK 기본 `HttpURLConnection`은 요청 본문을 스트리밍으로 보낼 때 401을 받으면 인증 재시도를 할 수 없어 예외를 던지고, 오류 본문을 읽지 않습니다.
- Spring의 HTTP 클라이언트는 다른 구현이 클래스패스에 없으면 이 기본 구현을 사용합니다.

#### 해결
- Apache HttpClient 5 의존성을 추가해 Spring Boot가 `HttpComponentsClientHttpRequestFactory`를 자동 선택하도록 변경
- 호출 코드는 그대로 두고 하위 전송 계층만 교체 (도서 검색 · OAuth용 `RestTemplate`은 기존 설정 유지)

<details>
<summary>후속 검증 (같은 버전으로 격리 재현)</summary>
<br />

Spring Boot 3.3.0 · Framework 6.1.8 · Java 21에서 401과 오류 JSON을 돌려주는 로컬 서버로 같은 POST를 보냈습니다.

| 호출 경로 | 401 응답 |
|---|---|
| `HttpURLConnection` + 요청 본문 스트리밍 | `HttpRetryException` |
| `RestTemplate` + `SimpleClientHttpRequestFactory` | `Unauthorized`, 본문 없음 |
| `RestTemplate` + `HttpComponentsClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |
| `RestTemplate` + `JdkClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |

전송 구현을 바꿔도 401 자체는 그대로입니다. 바뀐 것은 실패 원인을 읽을 수 있게 된 점이고, 인증 실패의 실제 원인은 응답 본문과 요청 설정으로 따로 확인해야 합니다.

</details>

#### 결과
- 같은 버전 재현에서 401이 나도 서버의 **오류 본문이 보존**되어 인증 실패 원인을 읽을 수 있음
- 상위 AI API와 하위 HTTP 전송 구현의 역할을 나눠, 변경이 닿는 범위를 AI 호출 경로로 확인

---

### 02. 느린 AI 생성을 요청에서 떼어 내고 재생성 조건을 둠

#### 문제 상황
리포트는 한 권의 기록 전체를 모델에 보내 생성합니다. 응답이 오래 걸리고 실패할 수도 있어, 요청 안에서 끝까지 기다리게 하면 화면이 멈추고 같은 요청이 반복될 수 있습니다. 기록이 그대로인데 다시 생성하는 것도 막아야 했습니다.

#### 해결
- 완독 여부와 기록 5개 이상을 검사한 뒤 `PENDING` 리포트를 먼저 저장하고 `202 Accepted` 응답
- `@TransactionalEventListener(AFTER_COMMIT)` + 전용 executor `@Async`로 커밋이 확정된 뒤 생성하고, 결과에 따라 `COMPLETED` / `FAILED`로 갱신
- 마지막 리포트의 기록 수 스냅샷과 비교해 새 기록이 없으면 거절하고, 같은 책은 하루 2회로 제한
- 해석은 모델에 맡기고, 단어 빈도와 출처 페이지는 서버에서 계산해 병합

<details>
<summary>남은 한계</summary>
<br />

- 비동기 작업이 프로세스 안에서 실행되어, 서버가 재시작되면 `PENDING` 작업을 자동으로 복구하지 않습니다.
- 기록 수 비교는 같은 수의 기록을 고친 경우를 감지하지 못합니다.
- 다시 설계한다면 DB 작업 테이블과 워커로 재시도 · 복구를 갖추겠습니다.

</details>

#### 결과
- 생성 요청은 **즉시 202로 응답**하고, 결과는 확정된 리포트 ID로 조회
- 새 기록이 있을 때만, 하루 2회까지 재생성
- 수치(단어 빈도 · 출처 페이지)는 모델 출력과 무관하게 같은 기록에서 같은 값

---

<details>
<summary><b>그 밖의 개선 (인증)</b></summary>
<br />

| 문제 | 원인 | 해결 |
|---|---|---|
| 새로고침하면 로그인이 풀림 | Access Token을 메모리에만 보관 | Refresh Token은 HttpOnly 쿠키로 두고, 앱 진입 시 `/auth/refresh` → `/users/me`로 복구 |
| 여러 요청이 동시에 401을 받으면 refresh가 중복 | 요청마다 refresh를 호출해 토큰 회전이 충돌 | Axios 인터셉터에서 `refreshPromise`를 공유해 refresh를 한 번만 수행 |
| OAuth 로그인과 탈퇴 재인증이 서로 덮어씀 | 두 흐름이 같은 state 쿠키를 사용 | `oauth_state` / `oauth_reauth_state`와 콜백 경로를 분리 |

</details>

## 🧰 기술

| 영역 | 기술 |
|---|---|
| Frontend | ![Vue.js](https://img.shields.io/badge/Vue%203-4FC08D?style=flat-square&logo=vuedotjs&logoColor=white) ![Vite](https://img.shields.io/badge/Vite-646CFF?style=flat-square&logo=vite&logoColor=white) ![Pinia](https://img.shields.io/badge/Pinia-E2B007?style=flat-square&logo=pinia&logoColor=white) ![Axios](https://img.shields.io/badge/Axios-5A29E4?style=flat-square&logo=axios&logoColor=white) |
| Backend | ![Java](https://img.shields.io/badge/Java%2021-ED8B00?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot%203.3-6DB33F?style=flat-square&logo=springboot&logoColor=white) ![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?style=flat-square&logo=springsecurity&logoColor=white) ![MyBatis](https://img.shields.io/badge/MyBatis-B4232A?style=flat-square) ![MySQL](https://img.shields.io/badge/MySQL-4479A1?style=flat-square&logo=mysql&logoColor=white) |
| AI | ![Spring AI](https://img.shields.io/badge/Spring%20AI%201.0-6DB33F?style=flat-square&logo=spring&logoColor=white) ![OpenAI](https://img.shields.io/badge/OpenAI%20호환%20API-412991?style=flat-square&logo=openai&logoColor=white) |
| Auth · 외부 API | ![JWT](https://img.shields.io/badge/JWT-000000?style=flat-square&logo=jsonwebtokens&logoColor=white) ![Kakao](https://img.shields.io/badge/Kakao%20OAuth-FFCD00?style=flat-square&logo=kakaotalk&logoColor=black) ![Naver](https://img.shields.io/badge/Naver%20OAuth%20·%20SMTP-03C75A?style=flat-square&logo=naver&logoColor=white) ![Aladin](https://img.shields.io/badge/알라딘%20도서%20API-1F6FB2?style=flat-square) |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/architecture-dark.png" />
  <img src="assets/architecture-light.png" width="100%" alt="PauseLog 서비스 아키텍처: Vue 3 클라이언트가 Spring Boot 서버에 REST로 요청하고, 서버는 Spring Security, Spring AI, MyBatis를 거쳐 카카오·네이버 OAuth, GMS, MySQL과 연결된다" />
</picture>

<details>
<summary>로컬 실행</summary>
<br />

```bash
# Backend (Java 21, MySQL 8)
cd BookLog_back
cp .env.example .env        # DB, JWT, OAuth, 메일, AI 키 입력
./mvnw spring-boot:run      # http://localhost:8080 · Swagger /swagger-ui.html

# Frontend (Node 20.19+)
cd BookLog-front
npm install && npm run dev  # http://localhost:5173
```

DB 스키마와 초기 데이터는 `BookLog_back/src/main/resources/schema.sql`, `data.sql`에 있습니다. API · AI 연동 문서, ERD는 [docs/project-docs.md](docs/project-docs.md)에 정리되어 있습니다.

</details>

## 👥 팀

| 팀장 · 기획 · BE · FE | BE · FE · 문서 |
| :---: | :---: |
| [**고우정**](https://github.com/kwoooj) | [김민재](https://github.com/minjaekim1122) |
| <sub>인증, 책 검색, 독서 세션, AI 리포트, 마이페이지, 디자인</sub> | <sub>내 서재, PauseLog 기록, 유사 구절 매칭, 커뮤니티</sub> |
