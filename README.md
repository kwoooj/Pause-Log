<div align="center">

# PauseLog

**읽다가 멈춘 문장, 그때의 생각**

같은 책이라도 사람마다 멈추는 문장이 다릅니다.<br />
멈춘 페이지, 구절, 생각을 남기고, 같은 구절에서 멈춘 다른 독자와 이어 주는 독서 기록 서비스입니다.

<sub>SSAFY 15기 관통 프로젝트 · 2인 · 2026.05 ~ 06 · 팀장 (기획 · BE · FE · AI)</sub>

<br />

[Features](#-features) · [My Role](#-my-role) · [Troubleshooting](#-troubleshooting) · [Tech Stack](#-tech-stack) · [Team](#-team)

</div>

<br />

## <img src="assets/icons/features.svg" width="22" height="22" align="absmiddle" alt="" /> Features

<table>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-02-reading-session.gif" width="100%" alt="타이머로 독서 세션을 시작하고 멈춘 페이지와 구절, 생각을 기록하는 화면" /><br />
      <b>읽는 중에 바로 기록</b><br />
      <sub>타이머를 멈추고 구절과 생각을 남긴 뒤 다시 읽기로</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-03-pauselog-matches.gif" width="100%" alt="내 기록과 비슷한 위치에서 멈춘 다른 독자의 기록" /><br />
      <b>같은 구절에서 멈춘 사람들</b><br />
      <sub>비슷한 페이지나 구절을 남긴 독자의 생각을 연결</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/pl-04-ai-report.gif" width="100%" alt="다 읽은 책의 기록을 정리한 AI 독서 리포트" /><br />
      <b>AI 독서 리포트</b><br />
      <sub>완독한 책의 기록으로 생각의 흐름을 정리</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/pl-05-mypage.gif" width="100%" alt="독서 잔디와 책을 꺼내 볼 수 있는 나의 책장" /><br />
      <b>독서 잔디와 나의 책장</b><br />
      <sub>책장에서 책을 꺼내면 표지가 보이고, 그 책의 기록만 모아 보기</sub>
    </td>
  </tr>
</table>

<br />

## <img src="assets/icons/role.svg" width="22" height="22" align="absmiddle" alt="" /> My Role

**서비스 기획**과 **독서 세션, AI 리포트, 인증**을 백엔드부터 화면까지 맡았습니다.

| 영역 | 핵심 |
|---|---|
| **기획** | 같은 문장에 대한 서로 다른 생각을 잇는 서비스 · 기록 → 매칭 → 리포트 흐름 설계 |
| **독서 세션** | 세션을 끝내지 않고 기록 후 복귀 · 종료 시 읽은 시간 · 페이지를 서재에 반영 |
| **AI 리포트** | Spring AI Tool Calling · `PENDING → COMPLETED / FAILED` 상태 관리 · 재생성 제한 |
| **인증** | JWT + HttpOnly Refresh Token 회전 · 카카오 / 네이버 OAuth · 비밀번호 재설정 메일 |
| **그 외** | 알라딘 도서 검색 · 마이페이지(스트릭, 히트맵, 나의 책장) · 전체 UI 디자인 |

<br />

## <img src="assets/icons/troubleshooting.svg" width="22" height="22" align="absmiddle" alt="" /> Troubleshooting

| | 문제 | 해결 | 결과 |
|---|---|---|---|
| [01](#01-ai-호출-실패-원인이-보이지-않음) | AI 호출 실패 원인이 안 보임 | 오류 본문을 버리던 HTTP 클라이언트 교체 | 401 **오류 메시지 확인** |

---

### 01. AI 호출 실패 원인이 보이지 않음

#### 문제 상황
GMS(OpenAI 호환 API) 호출이 실패하면 로그에 `HttpRetryException`만 남았습니다. 서버가 왜 거절했는지 알려 주는 오류 메시지는 어디에도 없었습니다.

#### 원인
JDK 기본 `HttpURLConnection`은 요청 본문을 스트리밍하다가 401을 받으면 재시도 예외를 던지고 서버가 보낸 오류 본문은 읽지 않습니다. 그래서 실패 원인을 알 수 없었습니다.

#### 해결
Apache HttpClient 5를 의존성에 추가했습니다. Spring은 이 라이브러리가 있으면 HTTP 전송 구현으로 자동 선택하기 때문에, 호출 코드나 도서 검색, OAuth용 클라이언트는 손대지 않았습니다.

#### 결과
- 401이 나도 **오류 본문이 그대로 전달**
- 인증 실패 원인을 로그에서 바로 확인

<details>
<summary>전송 구현별 401 응답 비교</summary>
<br />

401과 오류 JSON을 돌려주는 테스트 서버에 같은 요청을 보냈습니다 (Spring Boot 3.3.0, Java 21).

| 전송 구현 | 401 응답 |
|---|---|
| `HttpURLConnection` (요청 본문 스트리밍) | `HttpRetryException` |
| `SimpleClientHttpRequestFactory` | `Unauthorized`, 본문 없음 |
| `HttpComponentsClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |
| `JdkClientHttpRequestFactory` | `Unauthorized`, **오류 JSON 보존** |

전송 구현을 바꿔도 401 자체는 그대로이고, 원인을 읽을 수 있는지만 달라집니다.

</details>

<br />

## <img src="assets/icons/stack.svg" width="22" height="22" align="absmiddle" alt="" /> Tech Stack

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

- DB 스키마와 초기 데이터: `BookLog_back/src/main/resources/schema.sql`, `data.sql`
- API와 AI 연동 문서, ERD: [docs/project-docs.md](docs/project-docs.md)

</details>

<br />

## <img src="assets/icons/team.svg" width="22" height="22" align="absmiddle" alt="" /> Team

| 팀장 · 기획 · BE · FE · AI | BE · FE · 문서 |
| :---: | :---: |
| [**고우정**](https://github.com/kwoooj) | [김민재](https://github.com/minjaekim1122) |
| <sub>인증, 책 검색, 독서 세션, AI 리포트, 마이페이지, 디자인</sub> | <sub>내 서재, PauseLog 기록, 유사 구절 매칭, 커뮤니티</sub> |
