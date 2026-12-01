import { apiClient } from './client'

export const photoApi = {
  upload: (eventId, files, onProgress) => {
    const formData = new FormData()
    files.forEach((file) => formData.append('files', file))
    return apiClient
      .post(`/events/${eventId}/photos`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress: (evt) => {
          if (onProgress && evt.total) {
            onProgress(Math.round((evt.loaded * 100) / evt.total))
          }
        },
      })
      .then((r) => r.data.data)
  },
  setSelection: (photoId, selected) =>
    apiClient.put(`/photos/${photoId}/selection`, { selected }).then((r) => r.data.data),
}
