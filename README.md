# PauseLog

> 교환 독서 플랫폼  
> 독서 중 인상 깊었던 구절과 생각을 기록하고, 같은 구절을 읽은 다른 사람들의 생각을 발견하세요.

## 목차

1. 프로젝트 개요
2. 팀원
3. 기술 스택
4. 프로젝트 구조
5. 프로젝트 실행
6. 주요 기능
7. 외부 API 활용 문서
8. AI 활용 문서
9. 트러블 슈팅
10. 회고

## 1. 프로젝트 개요

PauseLog는 독서 중 잠시 멈추게 만든 문장과 그때의 생각을 기록하는 독서 기록 서비스입니다.
PauseLog의 핵심은 단순한 개인 기록을 넘어, 같은 책의 비슷한 페이지에서 비슷한 구절을 기록한 다른 사용자의 생각을 발견하도록 연결하는 데 있습니다. 완독 후에는 누적된 PauseLog를 바탕으로 AI 독서 리포트를 생성해, 한 권의 책을 읽어 온 자신의 생각 흐름을 돌아볼 수 있습니다.

### 서비스 목표

- 독서 중 인상 깊은 구절과 감상을 페이지 단위로 기록합니다.
- 내 서재, 독서 상태, 독서 시간, 읽은 페이지를 함께 관리합니다.
- 같은 책을 읽는 사용자들의 유사 구절 기록을 연결합니다.
- 완독 후 개인 기록 기반의 AI 독서 리포트를 제공합니다.

## 2. 팀원

| 이름 | 역할 | 담당 영역 |
| --- | --- | --- |
| 고우정 | 팀장 | 사용자 인증, 책 검색, 독서 세션, AI 독서 리포트, 마이페이지와 활동, 디자인 |
| 김민재 | 팀원 | 내 서재, PauseLog, 유사도 계산, 커뮤니티, 문서화 |

## 3. 기술 스택

| 영역 | 기술 |
| --- | --- |
| Frontend | Vue 3, Vite, Vue Router, Pinia, Axios |
| Backend | Java 21, Spring Boot 3.3, Spring Security, MyBatis |
| Database | MySQL |
| Auth | JWT, HttpOnly Cookie, Kakao OAuth, Naver OAuth |
| AI | Spring AI, OpenAI-compatible API, Gemini API 설정 |
| External API | Aladin Book API, Naver Book Search API, Kakao OAuth, Naver OAuth |
| Mail | Naver SMTP |
| API Docs | springdoc-openapi, Swagger UI |
| Build | npm, Maven Wrapper |

### 시스템 아키텍처

```mermaid
flowchart LR
    User["사용자"] --> FE["Vue 3 / Vite Frontend"]
    FE --> API["Spring Boot Backend"]
    API --> DB[("MySQL")]
    API --> Aladin["Aladin Book API"]
    API --> NaverBook["Naver Book Search API"]
    API --> OAuth["Kakao / Naver OAuth"]
    API --> Mail["Naver SMTP"]
    API --> AI["Spring AI / OpenAI-compatible API"]
```

## 4. 프로젝트 구조

```text
PauseLog/
├── BookLog-front/                 # Vue/Vite 프론트엔드
│   ├── src/
│   │   ├── api/                   # Axios API 모듈
│   │   ├── assets/                # 전역 스타일 변수
│   │   ├── components/            # 공통/도메인 컴포넌트
│   │   ├── router/                # 화면 라우팅과 인증 가드
│   │   ├── stores/                # Pinia 인증 상태
│   │   └── views/                 # 화면 단위 Vue 컴포넌트
│   ├── package.json
│   └── vite.config.js
│
├── BookLog_back/                  # Spring Boot 백엔드
│   ├── src/main/java/com/booklog/
│   │   ├── domain/                # 도메인별 controller/service/dao/dto/model
│   │   ├── external/              # 외부 API, AI 연동
│   │   └── global/                # 보안, 설정, 예외 처리
│   ├── src/main/resources/
│   │   ├── mapper/                # MyBatis XML mapper
│   │   ├── schema.sql             # DB 스키마
│   │   ├── data.sql               # 초기 데이터
│   │   └── application.properties
│   ├── .env.example
│   └── pom.xml
│
└── README.md
```

### 백엔드 도메인 구조

| 도메인 | 역할 |
| --- | --- |
| `auth`, `user` | 회원가입, 로그인, 토큰 재발급, OAuth, 프로필 관리 |
| `book` | 외부 도서 검색, 로컬 도서 조회, 책 상세 |
| `library` | 내 서재 등록, 상태 변경, 별점, 개인별 책 정보 관리 |
| `readingSession` | 독서 시간, 읽은 페이지, 세션 기록 |
| `pauselog` | 인용 구절과 감상 기록 |
| `community` | 댓글, 좋아요, 유사 구절 매칭 |
| `notification` | 좋아요/댓글 알림 |
| `activity` | 스트릭, 히트맵 |
| `report` | AI 독서 리포트 생성과 조회 |

### ER Diagram

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : has
    USERS ||--o{ USER_BOOKS : owns
    USERS ||--o{ PAUSE_LOGS : writes
    USERS ||--o{ READING_SESSIONS : records
    USERS ||--o{ BOOK_REPORTS : requests
    BOOKS ||--o{ USER_BOOKS : included
    BOOKS ||--o{ PAUSE_LOGS : contains
    BOOKS ||--o{ READING_SESSIONS : read
    BOOKS ||--o{ BOOK_REPORTS : summarized
    PAUSE_LOGS ||--o{ PAUSE_LOG_COMMENTS : has
    PAUSE_LOGS ||--o{ PAUSE_LOG_LIKES : liked
    PAUSE_LOGS ||--o{ PAUSE_LOG_MATCHES : matched
    PAUSE_LOGS ||--o{ NOTIFICATIONS : triggers
```

### 데이터베이스 주요 테이블

| 테이블 | 역할 |
| --- | --- |
| `users` | 사용자, 프로필, OAuth 제공자, 비밀번호 재설정 정보 |
| `refresh_tokens` | Refresh Token 해시와 만료/폐기 상태 |
| `books` | 도서 기본 정보 |
| `user_books` | 사용자별 서재, 읽기 상태, 진행률, 별점 |
| `pause_logs` | 인용문과 감상 기록 |
| `pause_log_comments` | PauseLog 댓글 |
| `pause_log_likes` | PauseLog 좋아요 |
| `pause_log_matches` | 유사 인용문 매칭 결과 |
| `reading_sessions` | 독서 세션 기록 |
| `notifications` | 좋아요/댓글 알림 |
| `user_streaks` | 연속 독서 활동 기록 |
| `book_reports` | AI 독서 리포트 |

## 5. 프로젝트 실행

### 실행 환경

- Node.js `20.19.0` 이상 또는 `22.12.0` 이상
- Java 21
- MySQL 8.x 권장
- npm
- Maven Wrapper

### 백엔드 실행

1. MySQL에서 스키마를 생성합니다.

```sql
SOURCE BookLog_back/src/main/resources/schema.sql;
```

필요하면 초기 데이터도 추가합니다.

```sql
SOURCE BookLog_back/src/main/resources/data.sql;
```

2. 백엔드 환경 변수를 준비합니다.

```bash
cd BookLog_back
Copy-Item .env.example .env
```

3. `.env` 값을 로컬 환경에 맞게 수정합니다.

```.env
DB_USERNAME=your_db_name
DB_PASSWORD=your_db_password

ALADIN_TTB_KEY=your_aladin_key

NAVER_CLIENT_ID=your_naver_client_id
NAVER_CLIENT_SECRET=your_naver_client_secret

KAKAO_CLIENT_ID=your_kakao_client_id
KAKAO_CLIENT_SECRET=your_kakao_client_secret
KAKAO_ADMIN_KEY=your_kakao_admin_key

MAIL_USERNAME=your_naver_mail_id
MAIL_PASSWORD=your_naver_mail_password

GEMINI_API_KEY=your_gemini_key
OPENAI_API_KEY=your_openai_key

JWT_SECRET=change_this_to_a_long_random_secret_at_least_32_chars
JWT_EXPIRATION_MILLIS=86400000 // 원하는 시간으로 조절(ms단위)
```

4. Spring Boot 서버를 실행합니다.

```bash
.\mvnw.cmd spring-boot:run
```

백엔드는 기본적으로 `http://localhost:8080`에서 실행됩니다. Swagger UI는 `http://localhost:8080/swagger-ui.html`에서 확인할 수 있습니다.

### 프론트엔드 실행

1. 의존성을 설치합니다.

```bash
cd BookLog-front
npm install
```

2. 필요하면 API 서버 주소를 지정합니다.

```properties
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

3. 개발 서버를 실행합니다.

```bsah
npm run dev
```

프론트엔드는 기본적으로 `http://localhost:5173`에서 실행됩니다.


## 6. 주요 기능

### 1) 사용자 인증

- 로컬 회원가입, 로그인, 로그아웃
- JWT Access Token과 HttpOnly Refresh Token 기반 인증
- Access Token 만료 시 자동 재발급
- 카카오/네이버 OAuth 로그인
- 비밀번호 찾기 및 재설정 메일 발송
- 회원 탈퇴 및 소셜 계정 재인증 탈퇴

### 2) 책 검색과 서재

- 알라딘/Naver 도서 API 기반 책 검색
- 인기 도서 조회
- 책 상세 정보, 평균 별점, 사용자별 별점 조회
- 내 서재 등록, 상태 변경, 삭제
- 읽고 싶은 책, 읽는 중인 책, 완독한 책 상태 관리
- 현재 페이지, 개인별 총 페이지, 개인 표시 제목, 별점 관리

### 3) 독서 세션

- 독서 시작/종료 페이지 기록
- 읽은 페이지 수와 독서 시간 저장
- 타이머, 스톱워치, 페이지 기록 모드 지원
- 사용자별 독서 세션 히스토리 조회

### 4) PauseLog

- 책의 특정 페이지와 인용 구절, 감상을 함께 기록
- 책별 공개 PauseLog 조회
- 내 전체 로그 및 책별 내 로그 조회
- PauseLog 상세, 수정, 삭제
- 로그 작성일 기반 독서 활동 기록

### 5) 커뮤니티

- PauseLog 댓글 작성, 수정, 삭제
- PauseLog 좋아요 토글
- 좋아요/댓글 알림 생성
- 동일 도서와 인접 페이지 범위에서 비슷한 인용 구절 매칭
- 인용문 정규화, 토큰화, 포함 유사도 기반 매칭

### 6) AI 독서 리포트

- 완독 상태이고 PauseLog가 5개 이상인 책에 대해 리포트 생성
- 비동기 이벤트 기반 AI 리포트 생성 요청
- 리포트 목록, 상세, ISBN별 최신 리포트 조회
- 새 로그가 추가된 경우 리포트 재생성 가능

### 7) 마이페이지와 활동

- 내 프로필 조회/수정
- 프로필 이미지 업로드
- 내가 쓴 댓글, 좋아요한 로그, 서재 히스토리 조회
- 독서 스트릭과 히트맵 조회
- 알림 목록, 읽음 처리, 삭제

## 7. 외부 API 활용 문서

### Aladin Book API

| 항목 | 내용 |
| --- | --- |
| 사용 목적 | 도서 검색, ISBN 기반 도서 상세 조회, 총 페이지 수 조회 |
| 주요 엔드포인트 | `ItemSearch.aspx`, `ItemLookUp.aspx` |
| 인증 정보 | `ALADIN_TTB_KEY` |
| 사용 위치 | `BookLog_back/src/main/java/com/booklog/external/aladin/AladinApiClient.java` |

알라딘 API는 도서 검색의 기본 데이터 소스로 사용됩니다. `ItemSearch`로 키워드 검색을 수행하고, `ItemLookUp`으로 ISBN 기반 상세 정보를 조회합니다. 응답의 `itemPage` 값을 활용해 책의 총 페이지 수를 저장합니다.

### Naver Book Search API

| 항목 | 내용 |
| --- | --- |
| 사용 목적 | 도서 검색 보완, ISBN 기반 표지 이미지 조회 |
| 주요 엔드포인트 | `/v1/search/book.json`, `/v1/search/book_adv.json` |
| 인증 정보 | `NAVER_CLIENT_ID`, `NAVER_CLIENT_SECRET` |
| 사용 위치 | `BookLog_back/src/main/java/com/booklog/external/naver/NaverApiClient.java` |

네이버 도서 API는 검색 결과 보완과 표지 이미지 조회에 사용됩니다. 요청 시 `X-Naver-Client-Id`, `X-Naver-Client-Secret` 헤더를 포함합니다.

### Kakao / Naver OAuth

| 항목 | 내용 |
| --- | --- |
| 사용 목적 | 소셜 로그인, 소셜 계정 탈퇴 전 재인증 |
| 제공자 | Kakao, Naver |
| Redirect URI | `http://localhost:5173/oauth/{provider}/callback` |
| Reauth Redirect URI | `http://localhost:5173/oauth/{provider}/reauth-withdraw/callback` |
| 사용 위치 | `BookLog_back/src/main/java/com/booklog/domain/user/service/OAuthServiceImpl.java` |

OAuth 로그인은 백엔드에서 인가 URL을 생성하고, 프론트엔드 콜백 화면이 `code`, `state`를 받아 백엔드 콜백 API로 전달하는 방식입니다. 로그인용 state 쿠키와 탈퇴 재인증용 state 쿠키를 분리해 흐름 충돌을 방지합니다.

### Naver SMTP

| 항목 | 내용 |
| --- | --- |
| 사용 목적 | 비밀번호 재설정 메일 발송 |
| SMTP Host | `smtp.naver.com` |
| Port | `465` |
| 인증 정보 | `MAIL_USERNAME`, `MAIL_PASSWORD` |
| 사용 위치 | `BookLog_back/src/main/java/com/booklog/domain/user/service/PasswordResetMailService.java` |

비밀번호 찾기 요청 시 재설정 토큰을 생성하고, `RESET_PASSWORD_BASE_URL`을 기준으로 재설정 링크를 만들어 메일로 발송합니다.

## 8. AI 활용 문서

### AI 리포트 생성 조건

- 사용자가 해당 책을 내 서재에 등록해야 합니다.
- 책 상태가 `COMPLETED`여야 합니다.
- 해당 책에 대한 사용자의 PauseLog가 5개 이상이어야 합니다.
- 이미 생성된 리포트가 있고 새 로그가 추가되지 않았다면 재생성을 제한합니다.
- 같은 날 동일 책 리포트 생성 요청은 최대 2회로 제한합니다.

### AI 리포트 생성 흐름

```mermaid
sequenceDiagram
    participant U as User
    participant FE as Frontend
    participant BE as Backend
    participant EVT as Event Listener
    participant AI as Spring AI
    participant DB as MySQL

    U->>FE: 리포트 생성 요청
    FE->>BE: POST /api/v1/reports/isbn/{isbn}/generate
    BE->>DB: 완독 상태와 PauseLog 개수 검증
    BE->>DB: PENDING 리포트 생성
    BE->>EVT: BookCompletedEvent 발행
    EVT->>AI: 사용자 로그 기반 리포트 생성
    AI-->>EVT: 구조화된 리포트 응답
    EVT->>DB: 리포트 결과 저장
    FE->>BE: 리포트 조회
```

### AI 출력 구성

AI 리포트는 사용자의 PauseLog를 바탕으로 다음 정보를 생성합니다.

| 항목 | 설명 |
| --- | --- |
| `bookIntroduction` | 사용자 기록에 맞춘 나만의 책 소개 |
| `flowSegments` | 독서 흐름을 4개 구간으로 나눈 감상 분석 |
| `topQuoteWords` | 인용문에서 자주 등장한 핵심 단어 |
| `topInsightWords` | 감상문에서 자주 등장한 핵심 단어 |
| `recommendedBooks` | 사용자의 기록 성향에 맞춘 추천 도서 2권 |

### 구현 위치

| 파일 | 역할 |
| --- | --- |
| `SpringAiBookReportService.java` | Spring AI ChatClient 기반 리포트 생성 |
| `BookReportTools.java` | AI가 참조할 사용자 로그, 닉네임, 도서 정보 도구 |
| `BookReportEventListener.java` | 비동기 이벤트를 받아 리포트 생성 실행 |
| `ReportServiceImpl.java` | 리포트 생성 조건 검증과 요청 처리 |

## 9. 트러블 슈팅

### 1) 새로고침 후 인증 상태가 사라지는 문제

문제: Access Token을 메모리에만 저장하기 때문에 페이지 새로고침 시 로그인 상태가 사라졌습니다.

해결: Refresh Token은 HttpOnly Cookie로 유지하고, 앱 진입 시 `/auth/refresh`와 `/users/me`를 순서대로 호출해 Access Token과 사용자 정보를 복구하도록 구성했습니다.

### 2) 동시에 여러 API가 401을 받아 Refresh 요청이 중복되는 문제

문제: 여러 요청이 동시에 만료된 Access Token으로 실패하면 Refresh Token Rotation 충돌이 발생할 수 있었습니다.

해결: 프론트엔드 Axios 응답 인터셉터에서 `refreshPromise`를 공유해 동시에 발생한 401 요청이 하나의 refresh 요청만 기다리도록 처리했습니다.

### 3) OAuth 로그인과 탈퇴 재인증 state 충돌

문제: 일반 OAuth 로그인과 탈퇴 재인증이 같은 state 쿠키를 사용하면 서로의 흐름을 덮어쓸 수 있었습니다.

해결: 로그인용 `oauth_state`와 탈퇴 재인증용 `oauth_reauth_state`를 분리하고, redirect URI도 별도 경로로 구성했습니다.

### 4) 인용문에서 자카드 유사도 계산이 길이에 따라서 결과 값이 변동이 심한 문제

문제: 비교되는 인용문의 길이가 차이가 심할 경우 합집합의 크기가 커져 결과 값에 차이가 발생할 수 있었습니다.

해결: 포함 유사도로 계산 방법을 변경하였으며, 기준 외에 최소 토큰 수, 최소 공통 토큰 수, 인접 페이지 범위를 함께 검증해 매칭 품질을 보정했습니다.

## 10. 회고

### 잘한 점

- 독서 기록, 서재, 커뮤니티, AI 리포트를 하나의 사용자 흐름으로 연결했습니다.
- Access Token과 Refresh Token 역할을 분리해 보안성과 사용성을 함께 고려했습니다.
- 외부 도서 API와 로컬 DB를 함께 사용해 검색과 상세 조회의 안정성을 높였습니다.
- AI 리포트 생성을 이벤트 기반으로 분리해 사용자 요청 흐름과 비동기 작업을 나누었습니다.

### 아쉬운 점

- 팀원별 상세 담당 내용과 배포 환경 문서는 추가 정리가 필요합니다.
- 운영 환경 기준의 로그 레벨, 비밀값 관리, 에러 모니터링 전략은 더 보강할 수 있습니다.
- AI 리포트 품질 평가지표와 재생성 정책은 실제 사용자 피드백에 맞춰 개선할 여지가 있습니다.

### 향후 개선 방향

- 배포 환경별 `.env` 예시와 CI/CD 문서 추가
- 실제 팀원 정보와 담당 기능 보강
- 리포트 생성 진행 상태 UI 개선
- 유사 구절 매칭 알고리즘 고도화
- 도서 추천과 독서 통계 기능 확장
