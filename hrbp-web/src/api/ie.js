import request from './request'

// 导入
export const importFile = (type, file) => {
  const fd = new FormData()
  fd.append('file', file)
  return request.post(`/ie/import/${type}`, fd, { headers: { 'Content-Type': 'multipart/form-data' } })
}
// 导出
export const exportUrl = name => `/api/ie/export/${name}`

// 岗位映射
export const refreshMapping = () => request.post('/ie/mapping/refresh')
export const getMappingPage = params => request.get('/ie/mapping/page', { params })
export const getMappingStats = () => request.get('/ie/mapping/stats')
export const switchMapping = id => request.post(`/ie/mapping/${id}/switch`)
export const ignoreMapping = id => request.post(`/ie/mapping/${id}/ignore`)

// 考勤规则
export const getShifts = () => request.get('/att/rules/shifts')
export const saveShift = data => request.post('/att/rules/shifts', data)
export const getAttGroups = () => request.get('/att/rules/groups')
export const saveAttGroup = data => request.post('/att/rules/groups', data)
export const getHolidays = () => request.get('/att/rules/holidays')
export const saveHoliday = data => request.post('/att/rules/holidays', data)
export const deleteHoliday = id => request.delete(`/att/rules/holidays/${id}`)
export const getExceptions = params => request.get('/att/exceptions', { params })
export const handleException = (id, action, note) => request.post(`/att/exceptions/${id}/${action}`, { note })
