import { apiClient } from './client'

export const galleryApi = {
  create: (eventId, pin) => apiClient.post(`/events/${eventId}/gallery`, { pin }).then((r) => r.data.data),
  publish: (galleryId) => apiClient.post(`/galleries/${galleryId}/publish`).then((r) => r.data.data),
  getForEvent: (eventId) =>
    apiClient
      .get(`/events/${eventId}/gallery`)
      .then((r) => r.data.data)
      .catch((err) => {
        if (err.response?.status === 404) return null
        throw err
      }),

  // Public / customer endpoints — no auth token needed
  getInfo: (shareToken) => apiClient.get(`/public/galleries/${shareToken}`).then((r) => r.data.data),
  verifyPin: (shareToken, pin) =>
    apiClient.post(`/public/galleries/${shareToken}/verify`, { pin }).then((r) => r.data.data),
  getPhotos: (shareToken, accessToken) =>
    apiClient
      .get(`/public/galleries/${shareToken}/photos`, { headers: { Authorization: `Bearer ${accessToken}` } })
      .then((r) => r.data.data),
}
