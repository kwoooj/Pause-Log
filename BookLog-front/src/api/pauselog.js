import api from './index';

export const fetchBookLogs = (isbn, page = 1, size = 10) =>
  api.get(`/books/${isbn}/logs`, { params: { page, size } });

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
