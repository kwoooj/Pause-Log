USE booklog;

INSERT INTO users (user_id, password, email, nickname, profile_image, bio, is_deleted, created_at) VALUES
('reader_kim', '$2b$10$hLoTD8xCjrLCDVzfVsVR1.puwbA7bVPA2nscsRFsQIiJ5pUh91g8G', 'kim@example.com', '책읽는김', NULL, '읽고, 멈추고, 생각한다.', FALSE, '2025-01-10 09:00:00'),
('book_lover', '$2b$10$hLoTD8xCjrLCDVzfVsVR1.puwbA7bVPA2nscsRFsQIiJ5pUh91g8G', 'lover@example.com', '북러버', NULL, NULL, FALSE, '2025-01-15 10:30:00'),
('page_turner', '$2b$10$hLoTD8xCjrLCDVzfVsVR1.puwbA7bVPA2nscsRFsQIiJ5pUh91g8G', 'page@example.com', '페이지터너', NULL, NULL, FALSE, '2025-02-01 11:00:00'),
('pause_master', '$2b$10$hLoTD8xCjrLCDVzfVsVR1.puwbA7bVPA2nscsRFsQIiJ5pUh91g8G', 'master@example.com', '사유의달인', NULL, '문장 앞에서 자주 멈춥니다.', FALSE, '2025-03-01 08:00:00'),
('ghost_user', '$2b$10$hLoTD8xCjrLCDVzfVsVR1.puwbA7bVPA2nscsRFsQIiJ5pUh91g8G', 'ghost@example.com', '탈퇴한사용자', NULL, NULL, TRUE, '2025-01-01 10:00:00');

INSERT INTO books (isbn, title, author, publisher, cover_url, description, total_pages, is_deleted) VALUES
('9788936434120', '소년이 온다', '한강', '창비', 'https://image.aladin.co.kr/product/4086/97/cover/8936434128_1.jpg', '역사의 고통과 기억을 다룬 소설', 216, FALSE),
('9788954699075', '마흔에 읽는 쇼펜하우어', '강용수', '유노북스', 'https://image.aladin.co.kr/product/32354/22/cover/8954699073_1.jpg', '삶과 마음을 돌아보는 철학 에세이', 280, FALSE),
('9788901260716', '트렌드 코리아 2024', '김난도 외', '미래의창', 'https://image.aladin.co.kr/product/32536/94/cover/8901260719_1.jpg', '소비 트렌드를 전망하는 책', 432, FALSE);

INSERT INTO user_books (user_id, isbn, status, current_page, read_start_date, read_complete_date) VALUES
('reader_kim', '9788936434120', 'COMPLETED', 216, '2025-05-01', '2025-05-15'),
('reader_kim', '9788954699075', 'READING', 120, '2025-05-16', NULL),
('book_lover', '9788936434120', 'READING', 50, '2025-05-10', NULL),
('page_turner', '9788901260716', 'WISH', 0, NULL, NULL);

INSERT INTO pause_logs (user_id, isbn, page_num, quoted_text, comment, is_deleted, log_date, created_at) VALUES
('reader_kim', '9788936434120', 45, '당신이 죽은 뒤 장례식을 치르지 못해 내 삶이 장례식이 되었습니다.', '문장을 읽고 오래 멈췄다. 기억의 무게가 깊게 남았다.', FALSE, '2025-05-05', '2025-05-05 21:00:00'),
('book_lover', '9788936434120', 47, '당신이 죽은 뒤 장례식을 치르지 못해 내 삶이 장례식이 되었습니다.', '상실이 개인의 삶을 어떻게 바꾸는지 보여주는 문장이라고 느꼈다.', FALSE, '2025-05-12', '2025-05-12 22:30:00'),
('reader_kim', '9788954699075', 102, '인생은 고통과 권태 사이를 오가는 시계추와 같다.', '위로보다 정직한 문장이라 이상하게 마음이 편해졌다.', FALSE, '2025-05-18', '2025-05-18 08:15:00'),
('pause_master', '9788901260716', 20, '시간 빈곤에 시달리는 현대인들', '시간을 아낀다고 생각했는데 오히려 흩어지고 있었다.', FALSE, '2025-05-19', '2025-05-19 09:00:00');

INSERT INTO pause_log_comments (log_id, user_id, content, is_deleted, created_at) VALUES
(1, 'book_lover', '저도 이 부분에서 오래 멈췄습니다.', FALSE, '2025-05-06 10:00:00'),
(1, 'page_turner', '문장의 힘이 정말 크네요.', FALSE, '2025-05-06 11:30:00'),
(2, 'reader_kim', '같은 문장을 다르게 받아들인 점이 흥미로워요.', FALSE, '2025-05-13 09:00:00');

INSERT INTO pause_log_likes (log_id, user_id, created_at) VALUES
(1, 'book_lover', '2025-05-05 22:00:00'),
(1, 'page_turner', '2025-05-06 11:00:00'),
(2, 'reader_kim', '2025-05-12 23:00:00');

INSERT INTO pause_log_matches (log_id_1, log_id_2, similarity_score, matched_reason, created_at) VALUES
(1, 2, 0.950, '같은 인용구를 바탕으로 상실과 기억에 대한 감상을 공유합니다.', '2025-05-13 00:00:00');

INSERT INTO user_streaks (user_id, current_streak, max_streak, last_log_date) VALUES
('reader_kim', 3, 10, '2025-05-18'),
('book_lover', 1, 5, '2025-05-12');

INSERT INTO book_reports (user_id, isbn, log_count, ai_summary, ai_book_recommendation, pdf_url, status, created_at) VALUES
('reader_kim', '9788936434120', 1,
 '{"summary":"상실과 기억에 대한 감상이 중심입니다.","keywords":["기억","상실"],"thought_change":"문장을 통해 역사의 무게를 개인의 삶으로 느꼈습니다.","dominant_emotion":"애도"}',
 '{"introduction":"기억과 애도에 대해 오래 생각하게 만드는 책입니다."}',
 'https://cdn.booklog.local/reports/reader_kim_9788936434120.pdf',
 'COMPLETED', '2025-05-16 02:00:00');
