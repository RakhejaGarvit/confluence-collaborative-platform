import api from './axios';

export const spacesAPI = {
  getAll: () => api.get('/spaces'),
  getById: (id) => api.get(`/spaces/${id}`),
  getByKey: (key) => api.get(`/spaces/key/${key}`),
  create: (data) => api.post('/spaces', data),
  update: (id, data) => api.put(`/spaces/${id}`, data),
  delete: (id) => api.delete(`/spaces/${id}`),
};
