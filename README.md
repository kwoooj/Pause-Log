# PauseLog 📖

> **AI 기반 교환 독서 플랫폼**
> 독서 중 인상 깊었던 구절과 생각을 기록하고, 같은 구절을 읽은 다른 사람들의 생각을 발견하세요.

---

## 목차

1. [프로젝트 개요](#1-프로젝트-개요)
2. [팀원](#2-팀원)
3. [기술 스택](#3-기술-스택)
4. [프로젝트 구조](#4-프로젝트-구조)
5. [시작하기](#5-시작하기)
6. [API 문서](#6-api-문서)
7. [주요 기능](#7-주요-기능)
8. [개발 현황](#8-개발-현황)

---

## 1. 프로젝트 개요

PauseLog는 독서 중 멈추게 된 구절(Pause)을 기록하고, AI 임베딩으로 비슷한 구절에 머문 다른 독자의 생각과 연결해주는 서비스입니다.

| 항목 | 내용 |
|------|------|
| 프로젝트명 | PauseLog |
| 버전 | v1.1 (개발 중) |
| 개발 기간 | 2026. 06 ~ |
| 서비스 유형 | 웹 서비스 (SPA + REST API) |

**핵심 가치**
- **구절 중심**: 책 전체 리뷰가 아닌 특정 구절에 집중
- **교환 독서**: AI 임베딩으로 같은 구절을 읽은 타 독자의 생각 연결
- **순수한 독서 경험**: 본인의 생각을 먼저 작성해야 타인의 기록 열람 가능

---

## 2. 팀원

| 이름 | 역할 | 담당 도메인 | GitHub |
|------|------|-------------|--------|
| \_\_\_ | BE | 회원 관리, 인증(JWT), 내 서재 | [@\_\_\_]() |
| \_\_\_ | BE | 독서 로그, 교환 독서(AI 임베딩), 활동 통계 | [@\_\_\_]() |
| \_\_\_ | BE | AI 독서 리포트, 외부 API(알라딘·Gemini) 연동 | [@\_\_\_]() |
| \_\_\_ | FE | 메인, 회원, 도서 검색, 내 서재 화면 | [@\_\_\_]() |
| \_\_\_ | FE | 로그 작성(2단계), 교환 독서, 로그 상세 화면 | [@\_\_\_]() |
| \_\_\_ | FE | 마이페이지, AI 리포트, 공통 컴포넌트 | [@\_\_\_]() |

> 팀원 추가 시 위 표에 행을 추가하면 됩니다.

---

## 3. 기술 스택

### Backend

| 분류 | 기술 | 버전 |
|------|------|------|
| Language | Java | 21 |
| Framework | Spring Boot | 3.3.x |
| ORM | MyBatis | 3.5.x |
| Database | MySQL | 8.0 |
| Security | Spring Security + JWT (JJWT) | 6.x |
| AI | Gemini API (리포트) / Spring AI + text-embedding-3-small (임베딩) | — |
| 외부 API | 알라딘 TTB API | — |
| API 문서 | SpringDoc OpenAPI (Swagger UI) | 3.x |
| Build | Maven | — |

### Frontend

| 분류 | 기술 | 버전 |
|------|------|------|
| Framework | Vue.js | 3.5.x |
| Build | Vite | 8.x |
| 상태관리 | Pinia | 3.x |
| 라우터 | Vue Router | 5.x |
| HTTP | Axios | 1.x |
| Node | Node.js | 20+ |

---

## 4. 프로젝트 구조

### 현재 구조

```
BookLogPJT/
├── BookLog-front/                   # Vue 3 프론트엔드
│   └── src/
│       ├── api/
│       │   ├── index.js             # Axios 인스턴스 (baseURL, 인터셉터)
│       │   ├── book.js              # 도서·서재 API
│       │   ├── pauselog.js          # 로그·댓글·좋아요·매칭 API
│       │   └── mypage.js            # 프로필·스트릭·리포트 API
│       ├── components/common/
│       │   └── Header.vue
│       ├── router/index.js          # 라우트 정의 + 인증 가드
│       ├── stores/auth.js           # 로그인 상태 (Pinia)
│       └── views/
│           ├── MainView.vue         # 메인 (로그인 폼 통합)
│           ├── book/
│           │   ├── BookMainView.vue     # 도서 검색
│           │   └── BookDetailView.vue   # 도서 상세 (로그 작성 폼 내장)
│           ├── pauselog/
│           │   ├── PauseLogMainView.vue   # 공개 로그 피드
│           │   └── PauseLogDetailView.vue # 로그 상세 (댓글·매칭 포함)
│           └── mypage/
│               └── MyPageMainView.vue    # 프로필·서재·스트릭·리포트 통합
│
├── BookLog_back/                    # Spring Boot 백엔드
│   └── src/main/java/com/booklog/
│       ├── domain/
│       │   ├── user/                # 회원가입·로그인·프로필
│       │   ├── book/                # 도서 검색 (알라딘 API + DB 캐시)
│       │   ├── library/             # 내 서재 CRUD + 진행률
│       │   ├── pauselog/            # 독서 로그 CRUD
│       │   ├── community/           # 댓글·좋아요·AI 매칭(Gemini 텍스트 비교)
│       │   ├── activity/            # 스트릭·월별 히트맵
│       │   └── report/              # AI 독서 리포트 (완독 이벤트 자동 생성)
│       ├── external/
│       │   ├── ai/                  # Gemini API 클라이언트
│       │   └── aladin/              # 알라딘 TTB API 클라이언트
│       └── global/
│           ├── config/              # Security·CORS·Async·RestTemplate 설정
│           ├── exception/           # 전역 예외 핸들러
│           └── security/            # JWT 필터·토큰 프로바이더
│   └── src/main/resources/
│       ├── mapper/                  # MyBatis XML (User·Book·Library·PauseLog·Community·Activity·Report)
│       ├── schema.sql
│       ├── dummyData.sql
│       └── application.properties
│
└── BookLog기획/                     # 기획 문서
```

---

### 완성 목표 구조

> 체크리스트 작업 완료 기준. 굵게 표시된 항목이 신규 추가되는 파일/패키지.

```
BookLogPJT/
├── BookLog-front/
│   └── src/
│       ├── api/
│       │   ├── index.js
│       │   ├── auth.js              # ★ 신규 — 회원가입·로그인·갱신·로그아웃
│       │   ├── book.js
│       │   ├── pauselog.js
│       │   ├── exchange.js          # ★ 신규 — 교환 독서 조회
│       │   ├── report.js            # ★ 신규 — 리포트 생성·조회
│       │   └── mypage.js
│       ├── components/common/
│       │   └── Header.vue           # ★ 수정 — 글로벌 검색창 추가
│       ├── router/index.js          # ★ 수정 — 12개 전체 화면 라우트 등록
│       ├── stores/
│       │   └── auth.js              # ★ 수정 — Refresh Token 쿠키 처리
│       └── views/
│           ├── MainView.vue         # ★ 수정 — 히어로·인기도서·문장들·How it works
│           ├── auth/
│           │   ├── RegisterView.vue # ★ 신규 — /register
│           │   └── LoginView.vue    # ★ 신규 — /login
│           ├── book/
│           │   ├── BookMainView.vue
│           │   └── BookDetailView.vue  # ★ 수정 — 나의 기록·인기 로그 탭 분리
│           ├── library/
│           │   └── LibraryView.vue  # ★ 신규 — /library (그리드·필터·정렬)
│           ├── log/
│           │   └── LogNewView.vue   # ★ 신규 — /logs/new (step 상태로 1·2단계 전환)
│           ├── pauselog/
│           │   ├── PauseLogDetailView.vue  # ★ 수정 — 교환 독서 버튼으로 교체
│           │   └── ExchangeView.vue        # ★ 신규 — /logs/:id/exchange
│           ├── report/
│           │   └── ReportView.vue   # ★ 신규 — /reports/:isbn
│           └── mypage/
│               ├── MyPageMainView.vue  # ★ 수정 — 히트맵 UI·타임라인 추가
│               └── MyPageEditView.vue  # ★ 신규 — /my/edit
│
├── BookLog_back/
│   └── src/main/java/com/booklog/
│       ├── domain/
│       │   ├── user/
│       │   │   └── controller/
│       │   │       ├── UserController.java
│       │   │       └── AuthController.java     # ★ 신규 — /auth/register·login·refresh·logout
│       │   ├── book/                            # ★ 수정 — popular·logs/top API 추가
│       │   ├── library/
│       │   ├── pauselog/
│       │   ├── community/                       # ★ 수정 — 댓글·좋아요만 담당으로 역할 축소
│       │   ├── exchange/                        # ★ 신규 — 교환 독서 전담 도메인
│       │   │   ├── controller/ExchangeController.java
│       │   │   ├── service/ExchangeService.java
│       │   │   ├── service/ExchangeServiceImpl.java
│       │   │   ├── service/EmbeddingService.java
│       │   │   ├── service/EmbeddingServiceImpl.java
│       │   │   ├── dao/LogEmbeddingDao.java
│       │   │   └── dao/LogConnectionDao.java
│       │   ├── activity/                        # ★ 수정 — 연간 히트맵·타임라인 API 추가
│       │   ├── report/                          # ★ 수정 — 트리거 변경 + 사유의 궤적 등 콘텐츠 보강
│       │   └── home/                            # ★ 신규 — 인기 도서·오늘의 문장 API
│       │       └── controller/HomeController.java
│       ├── external/
│       │   ├── ai/                              # ★ 수정 — 리포트용 Gemini 클라이언트 유지
│       │   └── aladin/
│       └── global/
│           ├── config/
│           └── security/
│               ├── JwtAuthenticationFilter.java
│               ├── JwtTokenProvider.java        # ★ 수정 — Refresh Token 생성·검증 추가
│               └── RefreshTokenDao.java         # ★ 신규
│   └── src/main/resources/
│       ├── mapper/
│       │   ├── (기존 7개 유지)
│       │   ├── RefreshTokenMapper.xml   # ★ 신규
│       │   ├── LogEmbeddingMapper.xml   # ★ 신규
│       │   ├── LogConnectionMapper.xml  # ★ 신규
│       │   └── HomeMapper.xml           # ★ 신규
│       ├── schema.sql                   # ★ 수정 — refresh_tokens·log_embeddings·log_connections 추가
│       ├── dummyData.sql
│       └── application.properties      # ★ 수정 — Spring AI embedding 설정 추가
│
└── BookLog기획/
```

---

## 5. 시작하기

### 5-1. 사전 요구사항

| 소프트웨어 | 버전 | 확인 명령 |
|------------|------|-----------|
| Java | 21 이상 | `java -version` |
| Maven | 3.6 이상 | `mvn -version` |
| MySQL | 8.0 | `mysql --version` |
| Node.js | 20 이상 | `node -v` |
| npm | 9 이상 | `npm -v` |

---

### 5-2. 데이터베이스 설정

```sql
-- MySQL 접속 후 실행
CREATE DATABASE booklog DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

이후 `BookLog_back/src/main/resources/schema.sql` 전체를 실행합니다.

```bash
mysql -u root -p booklog < BookLog_back/src/main/resources/schema.sql

# 테스트용 더미 데이터 (선택)
mysql -u root -p booklog < BookLog_back/src/main/resources/dummyData.sql
```

---

### 5-3. 환경 변수 설정 (백엔드)

`BookLog_back/` 디렉토리에 `.env` 파일을 생성합니다. (`.env.example` 참고)

```bash
cp BookLog_back/.env.example BookLog_back/.env
```

`.env` 파일을 열어 아래 값을 채웁니다.

```properties
# DB 접속 정보
DB_USERNAME=ssafy
DB_PASSWORD=your_db_password

# 알라딘 TTB API 키 (https://www.aladin.co.kr/ttb/wblog_attbDetail.aspx)
ALADIN_TTB_KEY=your_aladin_key

# Google Gemini API 키 (AI 리포트 생성용)
GEMINI_API_KEY=your_gemini_key

# OpenAI / GMS SSAFY API 키 (임베딩 생성용)
OPENAI_API_KEY=your_openai_key

# JWT 서명 비밀키 (32자 이상 랜덤 문자열 권장)
JWT_SECRET=change_this_to_a_long_random_secret_at_least_32_chars
JWT_EXPIRATION_MILLIS=1800000
```

> API 키가 없으면 AI 관련 기능(교환 독서 매칭, 독서 리포트)이 fallback 응답을 반환합니다. 나머지 기능은 정상 동작합니다.

---

### 5-4. 백엔드 실행

```bash
cd BookLog_back

# 의존성 설치 및 빌드
mvn clean install -DskipTests

# 실행
mvn spring-boot:run
```

서버가 정상 기동되면 아래 주소로 접근 가능합니다.

| 항목 | URL |
|------|-----|
| API 서버 | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |

---

### 5-5. 프론트엔드 실행

```bash
cd BookLog-front

# 의존성 설치
npm install

# 개발 서버 실행
npm run dev
```

| 항목 | URL |
|------|-----|
| 개발 서버 | http://localhost:5173 |

> 백엔드가 `8080`에서 실행 중이어야 API 호출이 정상 동작합니다.

---

### 5-6. 빌드 (배포용)

```bash
# 프론트엔드 빌드 (dist/ 폴더 생성)
cd BookLog-front && npm run build

# 백엔드 패키징
cd BookLog_back && mvn clean package -DskipTests
# 실행: java -jar target/BookLog_back-0.0.1-SNAPSHOT.jar
```

---

## 6. API 문서

Swagger UI: **http://localhost:8080/swagger-ui.html** (서버 실행 후 접근)

전체 API 목록은 [`API_명세서.md`](./API_명세서.md)를 참고하세요.

**API 현황 요약** (2026-06-09 기준)

| 도메인 | 전체 | 구현 | 수정 필요 | 미구현 |
|--------|------|------|-----------|--------|
| Auth | 4 | 2 | 0 | 2 |
| Users | 3 | 3 | 0 | 0 |
| Books | 7 | 4 | 0 | 1 |
| Library | 4 | 4 | 0 | 0 |
| PauseLog | 6 | 6 | 0 | 0 |
| Community | 6 | 4 | 1 | 1 |
| Activity | 3 | 1 | 1 | 1 |
| Report | 4 | 0 | 2 | 2 |
| Home | 2 | 0 | 0 | 2 |
| **합계** | **39** | **24** | **4** | **9** |

---

## 7. 주요 기능

### 🔐 회원 관리
- 이메일 + 닉네임 회원가입 / 로그인
- JWT 인증 (Access Token 30분 / Refresh Token 7일 — 구현 예정)

### 📚 내 서재
- 알라딘 API 연동 도서 검색 (한 번 조회된 도서는 로컬 DB 캐시)
- 읽고 싶어요 / 읽는 중 / 다 읽었어요 3단계 상태 관리
- 독서 진행률 (현재 페이지 / 전체 페이지)

### ✍️ 독서 로그 (PauseLog)
- 2단계 UI: ① 구절 입력 → ② "이 문장이 마음에 닿은 이유는?" 질문과 함께 생각 작성
- 댓글 / 좋아요

### 🔄 교환 독서 (핵심 기능)
- 로그 저장 시 Spring AI `text-embedding-3-small`로 구절 벡터화 (비동기)
- 동일 도서 + 페이지 ±1 범위 후보 내 코사인 유사도 0.75↑ → 타 독자 생각 연결
- 유사 구절 없을 경우 페이지 ±3 거리 기반 Fallback
- **열람 조건**: 본인이 먼저 생각을 작성해야 타인의 기록 열람 가능

### 🤖 AI 독서 리포트
- 5개 이상 로그 작성 후 리포트 생성 요청 가능
- Gemini API로 사유의 궤적 3단계 / Most Meaningful Quotes / 나만의 책 소개 생성

### 📊 마이페이지
- 독서 스트릭 (연속 기록 일수)
- 연간 히트맵 (GitHub 잔디밭 스타일)
- 최근 활동 타임라인

---

## 8. 개발 현황

> 상세 내용: [`구현_완성도_분석.md`](./구현_완성도_분석.md) | [`Claude_Code_체크리스트.md`](./Claude_Code_체크리스트.md)

### 완료

- [x] 프로젝트 환경 구성 (Spring Boot, Vue 3, MySQL 스키마)
- [x] 회원가입 / 로그인 (JWT Access Token)
- [x] 알라딘 API 연동 도서 검색 + 로컬 DB 캐시
- [x] 내 서재 CRUD + 독서 상태·진행률 관리
- [x] 독서 로그 CRUD + 댓글 + 좋아요
- [x] AI 유사 구절 매칭 기초 구조 (Gemini 텍스트 비교 방식)
- [x] 독서 스트릭 / 히트맵 API
- [x] Swagger UI 연동

### 진행 예정

- [ ] Refresh Token + 로그아웃 (AUTH-03, AUTH-04)
- [ ] Spring AI 임베딩 기반 교환 독서로 전환 (EXC-01~06)
- [ ] 로그 작성 2단계 UI (LOG-02)
- [ ] 교환 독서 전용 화면 `/logs/:id/exchange`
- [ ] AI 독서 리포트 생성 API + 화면 (RPT-01~06)
- [ ] 메인화면 완성 (주간 인기 도서, 오늘의 문장들, How It Works)
- [ ] 내 서재 전용 화면 `/library`
- [ ] 마이페이지 연간 히트맵 UI + 최근 활동 타임라인

---

## 브랜치 전략

```
main        ← 배포 브랜치 (안정 버전만)
dev         ← 통합 브랜치 (PR 대상)
feature/*   ← 기능 개발 브랜치
  예: feature/exchange-embedding
      feature/report-ui
hotfix/*    ← 긴급 버그 수정
```

> PR은 `dev` 브랜치 대상으로 생성하고, 리뷰 후 머지합니다.

---

## 관련 문서

| 문서 | 설명 |
|------|------|
| [`API_명세서.md`](./API_명세서.md) | 전체 REST API 목록 및 Request/Response 명세 |
| [`구현_완성도_분석.md`](./구현_완성도_분석.md) | SRS 대비 현재 구현 현황 및 불필요 기능 분석 |
| [`Claude_Code_체크리스트.md`](./Claude_Code_체크리스트.md) | 완성을 위한 작업 순서 체크리스트 |
| [`Claude_Code_작업개념_설명.md`](./Claude_Code_작업개념_설명.md) | 각 작업의 개념·구현 방식 설명 |
| `PauseLog_SRS_v1.1_1.docx` | 소프트웨어 요구사항 명세서 |
| `PauseLog_WBS_v1.1.xlsx` | 작업 분류 구조 |
