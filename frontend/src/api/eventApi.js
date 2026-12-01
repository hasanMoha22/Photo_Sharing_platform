import { apiClient } from './client'

export const eventApi = {
  list: (params) => apiClient.get('/events', { params }).then((r) => r.data.data),
  get: (id) => apiClient.get(`/events/${id}`).then((r) => r.data.data),
  create: (payload) => apiClient.post('/events', payload).then((r) => r.data.data),
  update: (id, payload) => apiClient.put(`/events/${id}`, payload).then((r) => r.data.data),
  remove: (id) => apiClient.delete(`/events/${id}`).then((r) => r.data),
  listMembers: (id) => apiClient.get(`/events/${id}/members`).then((r) => r.data.data),
  addMember: (id, email) => apiClient.post(`/events/${id}/members`, { email }).then((r) => r.data.data),
  removeMember: (id, userId) => apiClient.delete(`/events/${id}/members/${userId}`).then((r) => r.data),
  listPhotosForAdmin: (id, params) => apiClient.get(`/events/${id}/photos`, { params }).then((r) => r.data.data),

  // Team member scope
  myAssignedEvents: (params) => apiClient.get('/team/events', { params }).then((r) => r.data.data),
  myPhotos: (eventId, params) => apiClient.get(`/events/${eventId}/my-photos`, { params }).then((r) => r.data.data),
}
