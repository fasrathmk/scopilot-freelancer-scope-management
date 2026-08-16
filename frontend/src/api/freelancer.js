import api from './client'

export function getFreelancer() {
  return api.get('/freelancer').then((res) => res.data)
}

export function updateFreelancer(payload) {
  return api.put('/freelancer', payload).then((res) => res.data)
}

export function getDashboard() {
  return api.get('/freelancer/dashboard').then((res) => res.data)
}

export function getDigitalTwin() {
  return api.get('/freelancer/digital-twin').then((res) => res.data)
}
