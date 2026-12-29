import api from './api'

const LEAVE_URL = '/api/leave'

export const getMyLeave = (year, signal) =>
  api.get(`${LEAVE_URL}/me`, { params: { year: year || undefined }, signal })

export const submitLeave = (dates) => api.post(`${LEAVE_URL}/requests`, dates)

export const getLeaveReviews = (signal) => api.get(`${LEAVE_URL}/reviews`, { signal })

export const decideLeave = (id, decision) =>
  api.put(`${LEAVE_URL}/reviews/${id}`, { decision })

export const getLeaveAssignments = (signal) => api.get(`${LEAVE_URL}/assignments`, { signal })

export const assignLeaveReviewer = (employeeId, reviewerId) =>
  api.put(`${LEAVE_URL}/assignments/${employeeId}`, { reviewerId })
