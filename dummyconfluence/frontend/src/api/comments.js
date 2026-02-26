import api from './axios';

export const commentsAPI = {
  getByPage: (pageId) => api.get(`/comments/page/${pageId}`),
  create: (data) => api.post('/comments', data),
  resolve: (id) => api.put(`/comments/${id}/resolve`),
  reopen: (id) => api.put(`/comments/${id}/reopen`),
  delete: (id) => api.delete(`/comments/${id}`),
};
