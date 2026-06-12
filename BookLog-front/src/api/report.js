import api from './index';

export const fetchMyReports = (page = 1, size = 10) =>
  api.get('/reports', { params: { page, size } });

export const fetchReportDetail = (reportId) =>
  api.get(`/reports/${reportId}`);

export const fetchReportByIsbn = (isbn) =>
  api.get(`/reports/isbn/${isbn}`);

export const generateReport = (isbn) =>
  api.post(`/reports/isbn/${isbn}/generate`);
