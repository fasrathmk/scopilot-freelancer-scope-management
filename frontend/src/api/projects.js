import api from './client'

export function listProjects() {
  return api.get('/projects').then((res) => res.data)
}

export function getProject(id) {
  return api.get(`/projects/${id}`).then((res) => res.data)
}

export function createProject(payload) {
  return api.post('/projects', payload).then((res) => res.data)
}

export function analyzeProject(id) {
  return api.post(`/projects/${id}/analyze`).then((res) => res.data)
}

export function decideProject(id, decision) {
  return api.post(`/projects/${id}/decision`, { decision }).then((res) => res.data)
}

export function getScope(id) {
  return api.get(`/projects/${id}/scope`).then((res) => res.data)
}

export function getScopeHistory(id) {
  return api.get(`/projects/${id}/scope/history`).then((res) => res.data)
}

export function analyzeRequest(id, message) {
  return api.post(`/projects/${id}/requests/analyze`, { message }).then((res) => res.data)
}

export function acceptScopeChange(id, payload) {
  return api.post(`/projects/${id}/scope/accept-change`, payload).then((res) => res.data)
}

export function completeProject(id, actualHours) {
  return api.post(`/projects/${id}/complete`, { actualHours }).then((res) => res.data)
}

export function cancelProject(id, reason) {
  return api.post(`/projects/${id}/cancel`, { reason }).then((res) => res.data)
}

export function deleteProject(id) {
  return api.delete(`/projects/${id}`).then((res) => res.data)
}
