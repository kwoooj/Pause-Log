// 메인 화면 전용 HTTP 요청 경로를 분리
import api from './index';

/**
 * 최근 7일 로그 수 기준 주간 인기 도서 Top 5를 조회한다.
 * Top 5 제한과 정렬은 백엔드 책임이므로 프론트에서 slice()하지 않는다.
 */
export const fetchPopularBooks = () =>
  api.get('/books/popular');

/**
 * 최근 7일 좋아요 수 기준 이주의 문장 Top 5를 조회한다.
 * API 응답 가공은 호출 화면에서 담당한다.
 */
export const fetchWeeklyQuotes = () =>
  api.get('/home/quotes');
