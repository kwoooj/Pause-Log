import api from './index';

export const fetchBookLogs = (isbn, page = 1, size = 10) =>
  api.get(`/books/${isbn}/logs`, { params: { page, size } });

/*
 * [내서재 고도화 4단계 - 완성 코드: 책 상세 나의 기록 정렬 API]
 * 역할: 로그인한 사용자의 특정 도서 로그를 페이지 단위로 조회하면서 선택된 정렬 기준을 함께 전달한다.
 */
export const fetchMyBookLogs = (isbn, page = 1, size = 10, sort = 'date_desc') =>
  api.get(`/users/me/books/${isbn}/logs`, { params: { page, size, sort } });

export const fetchMyLogs = (page = 1, size = 20) =>
  api.get('/users/me/logs', { params: { page, size } });

export const fetchLogDetail = (logId) => api.get(`/logs/${logId}`);

export const createLog = ({ isbn, pageNum, quotedText, comment, logDate }) =>
  api.post('/logs', { isbn, pageNum, quotedText, comment, logDate });

export const updateLog = (logId, payload) => api.put(`/logs/${logId}`, payload);

export const deleteLog = (logId) => api.delete(`/logs/${logId}`);

export const fetchComments = (logId) => api.get(`/logs/${logId}/comments`);

export const addComment = (logId, content) => api.post(`/logs/${logId}/comments`, { content });

/*
 * [작업 실행 순서 6.5 - 완성 코드: 댓글 수정 API 함수]
 * 역할: 로그 상세 화면에서 댓글 수정 저장 시 백엔드 6.4 단계의 PUT API를 호출한다.
 * 기능: 댓글 본문 content만 요청 body로 전달하고, 응답으로 수정된 CommentResponse를 받는다.
 */
export const updateComment = (logId, commentId, content) =>
  api.put(`/logs/${logId}/comments/${commentId}`, { content });

export const deleteComment = (logId, commentId) => api.delete(`/logs/${logId}/comments/${commentId}`);

export const toggleLogLike = (logId) => api.post(`/logs/${logId}/likes`);

export const fetchAiMatches = (logId) => api.get(`/logs/${logId}/matches`);

export const refreshAiMatches = (logId) => api.post(`/logs/${logId}/matches/refresh`);
