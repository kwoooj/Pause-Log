<div align="center">

# PauseLog

**읽다가 멈춘 문장, 그때의 생각**

같은 책이라도 사람마다 멈추는 문장이 다릅니다.<br />
멈춘 페이지 · 구절 · 생각을 남기고, 같은 구절에서 멈춘 다른 독자와 이어 주는 독서 기록 서비스입니다.

<sub>2026.06 · 2인 팀 · 팀장 (기획 · BE · FE)</sub>

<br />

[주요 기능](#-주요-기능) · [담당 역할](#-담당-역할) · [트러블슈팅](#-트러블슈팅) · [기술](#-기술) · [팀](#-팀)

</div>

> [!NOTE]
> 데모는 실제 프론트엔드에 목업 API를 연결해 녹화했습니다. 책 표지는 실제 판본, 기록 속 문장은 저작권이 끝난 고전, AI 리포트는 저장된 예시입니다.

## ✨ 주요 기능

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-02-reading-session.gif" width="100%" alt="타이머로 독서 세션을 시작하고 멈춘 페이지와 구절, 생각을 기록하는 화면" /><br />
      <b>읽는 중에 바로 기록</b><br />
      <sub>타이머를 멈추고 구절 · 생각을 남긴 뒤 다시 읽기로</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-03-pauselog-matches.gif" width="100%" alt="내 기록과 비슷한 위치에서 멈춘 다른 독자의 기록" /><br />
      <b>같은 구절에서 멈춘 사람들</b><br />
      <sub>비슷한 페이지 · 구절을 남긴 독자의 생각을 연결</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-04-ai-report.gif" width="100%" alt="다 읽은 책의 기록을 정리한 AI 독서 리포트" /><br />
      <b>AI 독서 리포트</b><br />
      <sub>완독한 책의 기록으로 생각의 흐름을 정리</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-05-mypage.gif" width="100%" alt="독서 잔디와 실제 책등 사진으로 꽂힌 책장" /><br />
      <b>독서 잔디와 나의 책장</b><br />
      <sub>실제 책등 책장에서 책을 꺼내 그 책의 기록만 보기</sub>
    </td>
  </tr>
</table>

## 🙋 담당 역할

**서비스 기획**과 **독서 세션 · AI 리포트 · 인증**을 백엔드부터 화면까지 맡았습니다.

| 영역 | 핵심 |
|---|---|
| **기획** | 같은 문장에 대한 서로 다른 생각을 잇는 서비스 · 기록 → 매칭 → 리포트 흐름 설계 |
| **독서 세션** | 세션을 끝내지 않고 기록 후 복귀 · 종료 시 읽은 시간 · 페이지를 서재에 반영 |
| **AI 리포트** | Spring AI Tool Calling · `PENDING → COMPLETED / FAILED` 상태 관리 · 재생성 제한 |
| **인증** | JWT + HttpOnly Refresh Token 회전 · 카카오 / 네이버 OAuth · 비밀번호 재설정 메일 |
| **그 외** | 알라딘 도서 검색 · 마이페이지(스트릭, 히트맵, 실제 책등 책장) · 전체 UI 디자인 |

## 🔧 트러블슈팅

| | 문제 | 해결 | 결과 |
|---|---|---|---|
| [01](#01-ai-호출-실패-원인이-보이지-않음) | AI 호출이 실패해도 원인이 보이지 않음 | HTTP 전송 구현을 HttpClient 5로 교체 | 401 **오류 본문 확인** |
| [02](#02-ai-리포트를-기다리는-동안-화면이-멈추지-않게) | 리포트 생성을 기다리는 동안 화면이 멈춤 | 먼저 저장하고 커밋 후 비동기 생성 | **즉시 응답**, 재생성 제한 |

### 01. AI 호출 실패 원인이 보이지 않음

**문제** &nbsp; GMS(OpenAI 호환 API) 호출이 실패하면 `HttpRetryException`만 남고, 서버가 보낸 오류 메시지는 볼 수 없었습니다.

**원인** &nbsp; JDK 기본 `HttpURLConnection`은 요청 본문을 스트리밍할 때 401을 받으면 재시도 예외를 던지고 오류 본문을 읽지 않습니다.

**해결** &nbsp; Apache HttpClient 5를 추가해 Spring이 이를 전송 구현으로 자동 선택하게 했습니다. 호출 코드와 도서 검색 · OAuth용 클라이언트는 그대로 둡니다.

**결과** &nbsp; 401이 나도 **오류 본문이 그대로 전달**되어 인증 실패 원인을 바로 확인할 수 있습니다. (같은 버전 재현 기준)

<details>
<summary>같은 버전으로 다시 재현한 결과</summary>
<br />

Spring Boot 3.3.0 · Java 21에서 401과 오류 JSON을 돌려주는 로컬 서버에 같은 POST를 보냈습니다.

| 전송 구현 | 401 응답 |
|---|---|
| `HttpURLConnection` (요청 본문 스트리밍) | `HttpRetryException` |
| `SimpleClientHttpRequestFactory` | `Unauthorized`, 본문 없음 |
| `HttpComponentsClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |
| `JdkClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |

전송 구현을 바꿔도 401 자체가 사라지지는 않습니다. 달라지는 것은 원인을 읽을 수 있는지입니다.

</details>

### 02. AI 리포트를 기다리는 동안 화면이 멈추지 않게

**문제** &nbsp; 리포트는 한 권의 기록 전체로 생성해 오래 걸리고 실패할 수도 있습니다. 요청 안에서 기다리면 화면이 멈추고 같은 요청이 반복됩니다.

**해결**
1. 완독 · 기록 5개 이상을 확인하고 `PENDING` 리포트를 저장한 뒤 바로 `202` 응답
2. 커밋이 끝난 뒤 별도 스레드에서 생성하고 `COMPLETED` / `FAILED`로 갱신
3. 새 기록이 없거나 같은 책을 하루 2회 넘게 요청하면 거절
4. 해석은 모델에 맡기고, 단어 빈도 · 출처 페이지는 서버가 계산

**결과** &nbsp; 생성 요청에 **즉시 응답**하고 결과는 리포트 ID로 조회합니다. 기록이 그대로면 다시 생성하지 않습니다.

<details>
<summary>남은 한계</summary>
<br />

- 작업이 서버 프로세스 안에서 돌아, 재시작되면 `PENDING` 작업을 자동 복구하지 않습니다.
- 기록 수로 변화를 판단해, 같은 수의 기록을 고친 경우는 감지하지 못합니다.
- 다시 만든다면 DB 작업 테이블과 워커로 재시도 · 복구를 갖추겠습니다.

</details>

<details>
<summary><b>그 밖의 개선 (인증)</b></summary>
<br />

| 문제 | 해결 |
|---|---|
| 새로고침하면 로그인이 풀림 | Refresh Token을 HttpOnly 쿠키로 두고, 앱 진입 시 `/auth/refresh` → `/users/me`로 복구 |
| 동시에 401이 나면 refresh가 중복 호출됨 | Axios 인터셉터에서 `refreshPromise`를 공유해 한 번만 갱신 |
| OAuth 로그인과 탈퇴 재인증이 서로 덮어씀 | `oauth_state` / `oauth_reauth_state` 쿠키와 콜백 경로 분리 |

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
