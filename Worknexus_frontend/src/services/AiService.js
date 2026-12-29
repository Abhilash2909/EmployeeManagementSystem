import api from "./api";

const RESOURCE = "/api/ai";

// body: { query, pageNo, pageSize }
export const aiSearch = (query, pageNo = 0, pageSize = 10) =>
  api.post(`${RESOURCE}/search`, { query, pageNo, pageSize });

export const aiChat = (message) =>
  api.post(`${RESOURCE}/chat`, { message });

export const aiInsights = () => api.get(`${RESOURCE}/insights`);

export const aiLeaveBalance = () => api.get(`${RESOURCE}/leave/balance`);

export const aiLeavePolicy = () => api.get(`${RESOURCE}/leave/policy`);

export const aiLeavePreview = ({ startDate, endDate }) =>
  api.post(`${RESOURCE}/leave/preview`, { startDate, endDate });

export const aiConfirmLeave = (previewId) =>
  api.post(`${RESOURCE}/leave/confirm`, { previewId });

export function aiCitationHref(path) {
  if (typeof path !== "string" || !path.startsWith(`${RESOURCE}/leave/policy/`)) return null;
  const apiUrl = new URL(api.defaults.baseURL, window.location.origin);
  const sourceUrl = new URL(path, apiUrl);
  return sourceUrl.origin === apiUrl.origin ? sourceUrl.href : null;
}
