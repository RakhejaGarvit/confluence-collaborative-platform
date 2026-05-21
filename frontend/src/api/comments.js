import api from './axios';

export const commentsAPI = {
  getByDocument: (documentId) => api.get(`/comments/document/${documentId}`),
  create: (data) => api.post('/comments', data),
  resolve: (id) => api.put(`/comments/${id}/resolve`),
  reopen: (id) => api.put(`/comments/${id}/reopen`),
  delete: (id) => api.delete(`/comments/${id}`),
};
