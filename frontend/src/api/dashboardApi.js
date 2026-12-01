import { apiClient } from './client'

export const dashboardApi = {
  stats: () => apiClient.get('/admin/stats').then((r) => r.data.data),
}
