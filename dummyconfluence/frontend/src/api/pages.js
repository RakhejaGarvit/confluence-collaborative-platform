import api from './axios';

export const pagesAPI = {
  getById: (id) => api.get(`/pages/${id}`),
  getBySpace: (spaceId) => api.get(`/pages/space/${spaceId}`),
  getRootPages: (spaceId) => api.get(`/pages/space/${spaceId}/root`),
  getChildPages: (parentId) => api.get(`/pages/parent/${parentId}`),
  search: (q) => api.get(`/pages/search`, { params: { q: q || '' } }),
  create: (data) => api.post('/pages', data),
  update: (id, data) => api.put(`/pages/${id}`, data),
  delete: (id) => api.delete(`/pages/${id}`),
};
export const accessRequestsAPI = {

  getMyPending: () =>
    api.get('/access-requests/my-pending'),
    getMyRequests: () =>
      api.get('/access-requests/my-requests'),


  approve: (requestId, role) =>
    api.post(`/access-requests/${requestId}/approve`, {
      role
    }),

  reject: (requestId) =>
    api.post(`/access-requests/${requestId}/reject`)
};



