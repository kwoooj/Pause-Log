import api from './index';

export const fetchMyInfo = () => api.get('/users/me');

export const updateMyInfo = (payload) => api.put('/users/me', payload);

export const fetchMyStreak = () => api.get('/activity/streaks');

export const fetchMyHeatmap = (year, month) => api.get('/activity/heatmap', { params: { year, month } });

export const fetchReports = (page = 1, size = 10) => api.get('/reports', { params: { page, size } });

export const fetchReportDetail = (reportId) => api.get(`/reports/${reportId}`);
