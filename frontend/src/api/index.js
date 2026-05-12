import request from '@/utils/request'

export const authApi = {
  login: (data) => request.post('/auth/login', data),
  register: (data) => request.post('/auth/register', data),
  getUser: () => request.get('/auth/user'),
  updateProfile: (data) => request.put('/auth/profile', data),
  updateFirstLogin: () => request.put('/auth/first-login')
}

export const userApi = {
  listPage: (params) => request.get('/user/list/page', { params }),
  getInfo: () => request.get('/user/info')
}

export const aircraftApi = {
  create: (data) => request.post('/aircraft', data),
  update: (id, data) => request.put(`/aircraft/${id}`, data),
  delete: (id) => request.delete(`/aircraft/${id}`),
  getById: (id) => request.get(`/aircraft/${id}`),
  getMy: () => request.get('/aircraft/my'),
  getMyPage: (params) => request.get('/aircraft/my/page', { params }),
  getMySummary: () => request.get('/aircraft/my/summary'),
  getListSummary: () => request.get('/aircraft/list/summary'),
  listPage: (params) => request.get('/aircraft/list/page', { params }),
  list: (params) => request.get('/aircraft/list', { params }),
  getPendingPage: (params) => request.get('/aircraft/pending/page', { params }),
  updateStatus: (id, status) => request.put(`/aircraft/${id}/status`, null, { params: { status } }),
  updateLocation: (id, lat, lng) => request.put(`/aircraft/${id}/location`, null, { params: { lat, lng } })
}

export const taskApi = {
  create: (data) => request.post('/tasks', data),
  update: (id, data) => request.put(`/tasks/${id}`, data),
  delete: (id) => request.delete(`/tasks/${id}`),
  getById: (id) => request.get(`/tasks/${id}`),
  getMy: () => request.get('/tasks/my'),
  getMyCommunity: () => request.get('/tasks/my/community'),
  getMyPage: (params) => request.get('/tasks/my/page', { params }),
  listPage: (params) => request.get('/tasks/list/page', { params }),
  list: (params) => request.get('/tasks/list', { params }),
  getPendingPage: (params) => request.get('/tasks/pending/page', { params }),
  updateStatus: (id, status) => request.put(`/tasks/${id}/status`, null, { params: { status } }),
  updateProgress: (id, progress) => request.put(`/tasks/${id}/progress`, null, { params: { progress } })
}

export const airspaceApplicationApi = {
  create: (data) => request.post('/airspace-applications', data),
  update: (id, data) => request.put(`/airspace-applications/${id}`, data),
  delete: (id) => request.delete(`/airspace-applications/${id}`),
  getById: (id) => request.get(`/airspace-applications/${id}`),
  getMy: () => request.get('/airspace-applications/my'),
  getPending: () => request.get('/airspace-applications/pending'),
  list: (params) => request.get('/airspace-applications/list', { params }),
  listPage: (params) => request.get('/airspace-applications/list/page', { params }),
  approve: (id, approverId, status, remark) => request.post(`/airspace-applications/${id}/approve`, null, { params: { approverId, status, remark } })
}

export const airspaceApi = {
  create: (data) => request.post('/airspace', data),
  update: (id, data) => request.put(`/airspace/${id}`, data),
  updateStatus: (id, status) => request.put(`/airspace/${id}/status`, null, { params: { status } }),
  delete: (id) => request.delete(`/airspace/${id}`),
  getById: (id) => request.get(`/airspace/${id}`),
  list: (params) => request.get('/airspace/list', { params }),
  listPage: (params) => request.get('/airspace/list/page', { params }),
  getEnabled: () => request.get('/airspace/enabled')
}


export const landingPointApi = {
  create: (data) => request.post('/landing-points', data),
  update: (id, data) => request.put(`/landing-points/${id}`, data),
  delete: (id) => request.delete(`/landing-points/${id}`),
  getById: (id) => request.get(`/landing-points/${id}`),
  getMy: () => request.get('/landing-points/my'),
  list: (params) => request.get('/landing-points/list', { params }),
  getEnabled: () => request.get('/landing-points/enabled')
}

export const flightLogApi = {
  create: (data) => request.post('/flight-logs', data),
  getById: (id) => request.get(`/flight-logs/${id}`),
  list: (params) => request.get('/flight-logs/list', { params })
}

export const notificationApi = {
  create: (data) => request.post('/notifications', data),
  delete: (id) => request.delete(`/notifications/${id}`),
  getById: (id) => request.get(`/notifications/${id}`),
  getMy: () => request.get('/notifications/my'),
  getMyPage: (params) => request.get('/notifications/my/page', { params }),
  getUnread: () => request.get('/notifications/my/unread'),
  getUnreadCount: () => request.get('/notifications/my/unread/count'),
  markAsRead: (id) => request.put(`/notifications/${id}/read`),
  markAllAsRead: () => request.put('/notifications/read-all')
}

export const statisticsApi = {
  getDashboard: () => request.get('/statistics/dashboard'),
  getByUser: () => request.get('/statistics/user'),
  getByRange: (startDate, endDate) => request.get('/statistics/range', { params: { startDate, endDate } }),
  getOverview: () => request.get('/statistics/overview'),
  // 导出预览
  getExportPreview: (dataTypes, startDate, endDate) => request.get('/statistics/export/preview', {
    params: { dataTypes, startDate, endDate }
  }),
  // 导出所有数据
  export: (format, dataTypes, startDate, endDate) => request.get('/statistics/export', {
    params: { format, dataTypes, startDate, endDate }
  }),
  // 导出选中数据
  exportSelected: (format, dataTypes, selectedIds) => request.get('/statistics/export/selected', {
    params: { format, dataTypes, selectedIds }
  })
}

export const publicApi = {
  getMapData: () => request.get('/public/map-data'),
  getMapDataV2: () => request.get('/public/map-data/v2'),
  getPublishedNews: () => request.get('/public/news'),
  getPublishedNewsPage: (params) => request.get('/public/news/page', { params }),
  getPublishedPolicy: () => request.get('/public/policy'),
  getPublishedPolicyPage: (params) => request.get('/public/policy/page', { params }),
  getPublishedNewsById: (id) => request.get(`/public/news/${id}`),
  getPublishedPolicyById: (id) => request.get(`/public/policy/${id}`)
}

export const newsApi = {
  list: (params) => request.get('/admin/news/list', { params }),
  getById: (id) => request.get(`/admin/news/${id}`),
  create: (data) => request.post('/admin/news', data),
  update: (id, data) => request.put(`/admin/news/${id}`, data),
  delete: (id) => request.delete(`/admin/news/${id}`),
  increaseViewCount: (id) => request.put(`/admin/news/${id}/view`)
}

export const policyApi = {
  list: (params) => request.get('/admin/policy/list', { params }),
  getById: (id) => request.get(`/admin/policy/${id}`),
  create: (data) => request.post('/admin/policy', data),
  update: (id, data) => request.put(`/admin/policy/${id}`, data),
  delete: (id) => request.delete(`/admin/policy/${id}`)
}

export const adminAutoJudgeApi = {
  getTaskConfig: () => request.get('/admin/auto-judge/config/task'),
  saveTaskConfig: (data, updateBy) => request.put('/admin/auto-judge/config/task', data, {
    params: { updateBy }
  }),
  getAircraftConfig: () => request.get('/admin/auto-judge/config/aircraft'),
  saveAircraftConfig: (data, updateBy) => request.put('/admin/auto-judge/config/aircraft', data, {
    params: { updateBy }
  }),
  getWarningConfig: () => request.get('/admin/auto-judge/config/warning'),
  saveWarningConfig: (data, updateBy) => request.put('/admin/auto-judge/config/warning', data, {
    params: { updateBy }
  }),
  evaluateTask: (id) => request.post(`/admin/auto-judge/evaluate/task/${id}`),
  evaluateAircraft: (id) => request.post(`/admin/auto-judge/evaluate/aircraft/${id}`)
}

export const systemNotificationApi = {
  list: (params) => request.get('/admin/system-notification/list', { params }),
  create: (data) => request.post('/admin/system-notification', data),
  update: (id, data) => request.put(`/admin/system-notification/${id}`, data),
  delete: (id) => request.delete(`/admin/system-notification/${id}`),
  searchTargets: (keyword) => request.get('/admin/system-notification/search-targets', { params: { keyword } }),
  getMy: (token) => request.get('/system-notifications/my', { headers: { Authorization: token } }),
  getUnreadCount: (token) => request.get('/system-notifications/unread/count', { headers: { Authorization: token } }),
  markAsRead: (id, token) => request.put(`/system-notifications/${id}/read`, {}, { headers: { Authorization: token } }),
  markAllAsRead: (token) => request.put('/system-notifications/read-all', {}, { headers: { Authorization: token } })
}

export const locationApi = {
  searchLocation: (keyword) => request.post('/location/search', { keyword }),
  searchPOI: (keyword, city) => request.get('/location/poi', { params: { keyword, city } }),
  reverseGeocode: (lng, lat) => request.get('/location/reverse', { params: { lng, lat } })
}

export const viewCountApi = {
  getViewCount: () => request.get('/view-count'),
  increment: () => request.post('/view-count/increment')
}

export const aiApi = {
  // 用户端
  userChat: (data) => request.post('/ai/user/chat', data),
  evaluateFlight: () => request.post('/ai/user/evaluate-flight'),
  consultPlan: (data) => request.post('/ai/user/consult-plan', data),
  // 管理员端
  adminChat: (data) => request.post('/ai/admin/chat', data),
  evaluateTask: (taskId) => request.post(`/ai/admin/evaluate-task/${taskId}`),
  evaluateAircraft: (aircraftId) => request.post(`/ai/admin/evaluate-aircraft/${aircraftId}`),
  predictConflicts: (data) => request.post('/ai/admin/predict-conflicts', data),
  suggestCapacity: (data) => request.post('/ai/admin/suggest-capacity', data)
}
