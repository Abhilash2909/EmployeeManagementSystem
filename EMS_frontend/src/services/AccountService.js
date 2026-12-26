import api from "./api";

const RESOURCE = "/api/accounts";

export const listUnlinkedAccounts = () => api.get(`${RESOURCE}/unlinked`);

export const approveAccount = (id, approval) =>
  api.put(`${RESOURCE}/${id}/approve`, approval);

export const rejectAccount = (id) => api.delete(`${RESOURCE}/${id}`);
