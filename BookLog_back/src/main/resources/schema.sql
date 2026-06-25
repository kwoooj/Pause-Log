DROP SCHEMA IF EXISTS booklog;
CREATE SCHEMA booklog DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE booklog;

DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS notifications;
DROP TABLE IF EXISTS user_streaks;
DROP TABLE IF EXISTS reading_sessions;
DROP TABLE IF EXISTS pause_log_matches;
DROP TABLE IF EXISTS pause_log_likes;
DROP TABLE IF EXISTS pause_log_comments;
DROP TABLE IF EXISTS book_reports;
DROP TABLE IF EXISTS pause_logs;
DROP TABLE IF EXISTS user_books;
DROP TABLE IF EXISTS books;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    user_id              VARCHAR(100) NOT NULL PRIMARY KEY,
    password             VARCHAR(255)          NULL        COMMENT '소셜 전용 계정은 NULL',
    email                VARCHAR(50)           NULL,
    nickname             VARCHAR(50)  NOT NULL,
    profile_image        TEXT,
    bio                  VARCHAR(200),
    is_deleted           BOOLEAN      NOT NULL DEFAULT FALSE,
    provider             VARCHAR(20)  NOT NULL DEFAULT 'LOCAL'  COMMENT 'LOCAL / KAKAO / NAVER',
    provider_id          VARCHAR(100)          NULL             COMMENT '소셜 플랫폼 고유 ID',
    reset_token          VARCHAR(36)           NULL             COMMENT '비밀번호 재설정 UUID 토큰',
    reset_token_expires  DATETIME              NULL             COMMENT '토큰 만료 시각 (발급 + 30분)',
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX idx_users_provider_provider_id
    ON users (provider, provider_id);

CREATE TABLE refresh_tokens (
    id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
    user_id     VARCHAR(100) NOT NULL,
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMP    NOT NULL,
    is_revoked  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE books (
    isbn          VARCHAR(20)  PRIMARY KEY,
    title         VARCHAR(100) NOT NULL,
    author        VARCHAR(100) NOT NULL,
    publisher     VARCHAR(100) NOT NULL,
    cover_url     TEXT,
    description   TEXT,
    total_pages   INT          NOT NULL DEFAULT 0,
    is_deleted    BOOLEAN      NOT NULL DEFAULT FALSE,
    short_summary TEXT,
    keyword       VARCHAR(255)
);

CREATE TABLE user_books (
    user_book_id       INT          AUTO_INCREMENT PRIMARY KEY,
    user_id            VARCHAR(100) NOT NULL,
    isbn               VARCHAR(20)  NOT NULL,
    status             ENUM('WISH', 'READING', 'COMPLETED') DEFAULT 'WISH',
    current_page       INT          DEFAULT 0,
    custom_total_pages INT          DEFAULT NULL,
    -- [내서재 고도화 6단계 - 완성 코드: 사용자별 별점 저장 컬럼]
    -- 역할: user_books 기준으로 0.5점~5.0점을 1~10 정수 스케일로 저장한다.
    rating             TINYINT UNSIGNED DEFAULT NULL,
    -- [내서재 고도화 7단계 - 완성 코드: 사용자별 표시 제목 저장 컬럼]
    -- 역할: 공용 books.title을 수정하지 않고 내 계정에서만 사용할 도서 표시 제목을 저장한다.
    custom_title       VARCHAR(100) DEFAULT NULL,
    read_start_date    DATE,
    read_complete_date DATE,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_books_user    FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_user_books_book    FOREIGN KEY (isbn)    REFERENCES books(isbn),
    CONSTRAINT uk_user_books_user_isbn UNIQUE (user_id, isbn)
);

-- 도서 상세 평균 별점은 캐시 컬럼 없이 user_books.rating을 실시간 집계한다.
-- ISBN으로 범위를 좁힌 뒤 rating만 읽도록 복합 인덱스를 추가해 평균/참여자 수 조회 비용을 줄인다.
CREATE INDEX idx_user_books_isbn_rating
    ON user_books (isbn, rating);

CREATE TABLE pause_logs (
    log_id      INT          AUTO_INCREMENT PRIMARY KEY,
    user_id     VARCHAR(100) NOT NULL,
    isbn        VARCHAR(20)  NOT NULL,
    page_num    INT,
    quoted_text TEXT         NOT NULL,
    comment     TEXT,
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    log_date    DATE         DEFAULT (CURRENT_DATE),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pause_logs_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_pause_logs_book FOREIGN KEY (isbn)    REFERENCES books(isbn)
);

CREATE TABLE pause_log_comments (
    comment_id INT          AUTO_INCREMENT PRIMARY KEY,
    log_id     INT          NOT NULL,
    user_id    VARCHAR(100) NOT NULL,
    content    TEXT         NOT NULL,
    is_deleted BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pause_log_comments_log  FOREIGN KEY (log_id)  REFERENCES pause_logs(log_id),
    CONSTRAINT fk_pause_log_comments_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE pause_log_likes (
    log_id     INT          NOT NULL,
    user_id    VARCHAR(100) NOT NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (log_id, user_id),
    CONSTRAINT fk_pause_log_likes_log  FOREIGN KEY (log_id)  REFERENCES pause_logs(log_id),
    CONSTRAINT fk_pause_log_likes_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE pause_log_matches (
    match_id         INT          AUTO_INCREMENT PRIMARY KEY,
    log_id_1         INT          NOT NULL,
    log_id_2         INT          NOT NULL,
    similarity_score DECIMAL(4,3) NOT NULL,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pause_log_matches_log_1 FOREIGN KEY (log_id_1) REFERENCES pause_logs(log_id),
    CONSTRAINT fk_pause_log_matches_log_2 FOREIGN KEY (log_id_2) REFERENCES pause_logs(log_id),
    CONSTRAINT uk_pause_log_match_pair UNIQUE (log_id_1, log_id_2)
);

CREATE TABLE reading_sessions (
    session_id   INT          AUTO_INCREMENT PRIMARY KEY,
    user_id      VARCHAR(100) NOT NULL,
    isbn         VARCHAR(20)  NOT NULL,
    user_book_id INT          NOT NULL,
    start_page   INT          NOT NULL DEFAULT 0,
    end_page     INT          NOT NULL DEFAULT 0,
    pages_read   INT          NOT NULL DEFAULT 0  COMMENT '읽은 페이지 수',
    duration_sec INT          NOT NULL DEFAULT 0  COMMENT '집중 시간(초)',
    mode         VARCHAR(20)  NOT NULL DEFAULT 'timer' COMMENT 'timer/stopwatch/pageonly',
    session_date DATE         NOT NULL DEFAULT (CURRENT_DATE),
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reading_sessions_user FOREIGN KEY (user_id)      REFERENCES users(user_id),
    CONSTRAINT fk_reading_sessions_book FOREIGN KEY (isbn)          REFERENCES books(isbn),
    CONSTRAINT fk_reading_sessions_ub   FOREIGN KEY (user_book_id) REFERENCES user_books(user_book_id) ON DELETE CASCADE
);

CREATE TABLE notifications (
    notification_id INT          AUTO_INCREMENT PRIMARY KEY,
    recipient_id    VARCHAR(100) NOT NULL COMMENT '알림 수신자 (로그 작성자)',
    actor_id        VARCHAR(100) NOT NULL COMMENT '행위자 (좋아요/댓글 남긴 사람)',
    type            ENUM('LIKE', 'COMMENT') NOT NULL,
    log_id          INT          NOT NULL,
    comment_id      INT          NULL COMMENT '댓글 알림의 경우 comment_id',
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_id) REFERENCES users(user_id),
    CONSTRAINT fk_notifications_actor     FOREIGN KEY (actor_id)     REFERENCES users(user_id),
    CONSTRAINT fk_notifications_log       FOREIGN KEY (log_id)       REFERENCES pause_logs(log_id)
);

CREATE TABLE user_streaks (
    user_id        VARCHAR(100) PRIMARY KEY,
    current_streak INT          NOT NULL DEFAULT 0,
    max_streak     INT          NOT NULL DEFAULT 0,
    last_log_date  DATE,
    CONSTRAINT fk_user_streaks_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE book_reports (
    report_id           INT          AUTO_INCREMENT PRIMARY KEY,
    user_id             VARCHAR(100) NOT NULL,
    isbn                VARCHAR(20)  NOT NULL,
    log_count           INT          DEFAULT 0,
    log_count_snapshot  INT          DEFAULT 0 COMMENT '리포트 생성 시점 로그 수',
    ai_summary          TEXT,
    ai_book_recommendation TEXT,
    pdf_url             VARCHAR(255),
    status              VARCHAR(20)  DEFAULT 'PENDING',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_book_reports_user FOREIGN KEY (user_id) REFERENCES users(user_id),
    CONSTRAINT fk_book_reports_book FOREIGN KEY (isbn)    REFERENCES books(isbn)
);
