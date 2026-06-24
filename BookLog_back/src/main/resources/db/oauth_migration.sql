-- ============================================================
-- ⚠️  이 파일은 기존 DB에 점진적으로 적용하는 마이그레이션입니다.
--     schema.sql 을 처음부터 (DROP → CREATE) 실행한 경우
--     이 파일은 실행하지 않아도 됩니다.
-- ============================================================

-- ── OAuth 소셜 로그인 마이그레이션 (구버전 DB 대상) ──────────

-- 1. password 컬럼 NULL 허용 (소셜 로그인 사용자는 비밀번호 없음)
ALTER TABLE users
    MODIFY COLUMN password VARCHAR(255) NULL;

-- 2. provider, provider_id 컬럼 추가
ALTER TABLE users
    ADD COLUMN provider    VARCHAR(20)  NOT NULL DEFAULT 'LOCAL'
        COMMENT '인증 제공자 (LOCAL / KAKAO / NAVER)'  AFTER is_deleted,
    ADD COLUMN provider_id VARCHAR(100) NULL
        COMMENT '소셜 플랫폼의 사용자 고유 ID'          AFTER provider;

-- 3. 소셜 계정 중복 방지 유니크 인덱스
CREATE UNIQUE INDEX idx_users_provider_provider_id
    ON users (provider, provider_id);

-- 4. user_id 컬럼 길이 확장 (VARCHAR(20) → VARCHAR(100))
--    소셜 userId = NAVER_{providerId} 형식 → 최대 70자 필요
SET FOREIGN_KEY_CHECKS = 0;

ALTER TABLE users               MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE refresh_tokens      MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE user_streaks        MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE user_books          MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE pause_logs          MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE pause_log_comments  MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE pause_log_likes     MODIFY COLUMN user_id VARCHAR(100) NOT NULL;
ALTER TABLE book_reports        MODIFY COLUMN user_id VARCHAR(100) NOT NULL;

SET FOREIGN_KEY_CHECKS = 1;

-- ── 비밀번호 재설정 마이그레이션 (구버전 DB 대상) ────────────

-- 5. 비밀번호 재설정 토큰 컬럼 추가
ALTER TABLE users
    ADD COLUMN reset_token         VARCHAR(36) NULL
        COMMENT '비밀번호 재설정 UUID 토큰'        AFTER provider_id,
    ADD COLUMN reset_token_expires DATETIME    NULL
        COMMENT '토큰 만료 시각 (발급 + 30분)'    AFTER reset_token;
