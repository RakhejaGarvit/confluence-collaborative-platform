import api from './axios';

export const versionsAPI = {
  getByDocument: (documentId) => api.get(`/documents/${documentId}/versions`),
  getVersion: (documentId, versionNumber) => api.get(`/documents/${documentId}/versions/${versionNumber}`),
  restore: (documentId, versionNumber) => api.post(`/documents/${documentId}/versions/${versionNumber}/restore`),
};
