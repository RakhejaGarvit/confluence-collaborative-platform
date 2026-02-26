import api from './axios';

export const versionsAPI = {
  getByPage: (pageId) => api.get(`/pages/${pageId}/versions`),
  getVersion: (pageId, versionNumber) => api.get(`/pages/${pageId}/versions/${versionNumber}`),
  restore: (pageId, versionNumber) => api.post(`/pages/${pageId}/versions/${versionNumber}/restore`),
};
