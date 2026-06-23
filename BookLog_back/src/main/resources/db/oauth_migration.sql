-- ============================================================
-- OAuth 소셜 로그인 DB 마이그레이션
-- 적용 순서: 1 → 2 → 3
-- ============================================================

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
--    provider = 'LOCAL' 은 provider_id 가 NULL 이므로 인덱스 충돌 없음
CREATE UNIQUE INDEX idx_users_provider_provider_id
    ON users (provider, provider_id);

-- 4. user_id 컬럼 길이 확장 (FK 참조 테이블 전체 포함)
--    소셜 userId = NAVER_{providerId} 형식 → 최대 70자 필요, 100자로 확장
--    FK 체크 임시 비활성화 후 일괄 변경 (데이터 손실 없음)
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
