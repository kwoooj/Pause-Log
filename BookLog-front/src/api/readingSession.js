import api from './index';

/**
 * 읽기 세션 저장
 * 백엔드에서 current_page 업데이트 + 스트릭 갱신까지 처리한다.
 */
export const saveReadingSession = (data) =>
  api.post('/reading-sessions', data);

/**
 * 내 읽기 세션 목록 조회 (최신순)
 */
export const fetchMyReadingSessions = (size = 30) =>
  api.get('/reading-sessions/me', { params: { size } });
