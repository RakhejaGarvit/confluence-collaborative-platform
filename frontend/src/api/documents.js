import api from './axios';

export const documentsAPI = {
  getById: (id) => api.get(`/documents/${id}`),
  getByWorkspace: (workspaceId) => api.get(`/documents/workspace/${workspaceId}`),
  getRootDocuments: (workspaceId) => api.get(`/documents/workspace/${workspaceId}/root`),
  getChildDocuments: (parentId) => api.get(`/documents/parent/${parentId}`),
  search: (q) => api.get(`/documents/search`, { params: { q: q || '' } }),
  create: (data) => api.post('/documents', data),
  update: (id, data) => api.put(`/documents/${id}`, data),
  delete: (id) => api.delete(`/documents/${id}`),
};

export const accessRequestsAPI = {
  getMyPending: () => api.get('/access-requests/my-pending'),
  getMyRequests: () => api.get('/access-requests/my-requests'),
  approve: (requestId, role) => api.post(`/access-requests/${requestId}/approve`, { role }),
  reject: (requestId) => api.post(`/access-requests/${requestId}/reject`),
};
