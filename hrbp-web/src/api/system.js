import request from './request'

// 系统管理
export const getUsers = params => request.get('/system/users', { params })
export const saveUser = data => request.post('/system/users', data)
export const toggleUserStatus = (id, status) => request.post(`/system/users/${id}/status/${status}`)
export const getUserRoles = id => request.get(`/system/users/${id}/roles`)
export const assignUserRoles = (id, roleIds) => request.post(`/system/users/${id}/roles`, { roleIds })
export const getRoles = () => request.get('/system/roles')
export const saveRole = data => request.post('/system/roles', data)
export const getRoleMenus = id => request.get(`/system/roles/${id}/menus`)
export const grantRoleMenus = (id, menuIds) => request.post(`/system/roles/${id}/menus`, { menuIds })
export const getMenuTree = () => request.get('/system/menus/tree')
export const getApprovals = (bizType, bizId) => request.get('/system/approvals', { params: { bizType, bizId } })

// 附件
export const uploadAttachment = (bizType, bizId, fileType, file) => {
  const fd = new FormData()
  fd.append('bizType', bizType)
  fd.append('bizId', bizId)
  if (fileType) fd.append('fileType', fileType)
  fd.append('file', file)
  return request.post('/attachment/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
}
export const getAttachments = (bizType, bizId) => request.get('/attachment/list', { params: { bizType, bizId } })
export const deleteAttachment = id => request.delete(`/attachment/${id}`)
export const previewUrl = id => `/api/attachment/preview/${id}`
