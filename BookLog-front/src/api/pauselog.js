import api from './index';

export const fetchBookLogs = (isbn, page = 1, size = 10) =>
  api.get(`/books/${isbn}/logs`, { params: { page, size } });

/*
 * [오류 교정 7번 - 완성 코드: 책 상세 나의 기록 전용 API]
 * 역할: 공개 책별 로그 API와 분리해, 로그인한 사용자의 특정 도서 로그만 페이지 단위로 조회한다.
 */
export const fetchMyBookLogs = (isbn, page = 1, size = 10) =>
  api.get(`/users/me/books/${isbn}/logs`, { params: { page, size } });

export const fetchMyLogs = (page = 1, size = 20) =>
  api.get('/users/me/logs', { params: { page, size } });

export const fetchLogDetail = (logId) => api.get(`/logs/${logId}`);

export const createLog = ({ isbn, pageNum, quotedText, comment, logDate }) =>
  api.post('/logs', { isbn, pageNum, quotedText, comment, logDate });

export const updateLog = (logId, payload) => api.put(`/logs/${logId}`, payload);

export const deleteLog = (logId) => api.delete(`/logs/${logId}`);

export const fetchComments = (logId) => api.get(`/logs/${logId}/comments`);

export const addComment = (logId, content) => api.post(`/logs/${logId}/comments`, { content });

export const deleteComment = (logId, commentId) => api.delete(`/logs/${logId}/comments/${commentId}`);

export const toggleLogLike = (logId) => api.post(`/logs/${logId}/likes`);

export const fetchAiMatches = (logId) => api.get(`/logs/${logId}/matches`);
