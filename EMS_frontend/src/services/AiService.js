import api from "./api";

const RESOURCE = "/api/ai";

// body: { query, pageNo, pageSize }
export const aiSearch = (query, pageNo = 0, pageSize = 10) =>
  api.post(`${RESOURCE}/search`, { query, pageNo, pageSize });

export const aiChat = (message) =>
  api.post(`${RESOURCE}/chat`, { message });

export const aiInsights = () => api.get(`${RESOURCE}/insights`);
