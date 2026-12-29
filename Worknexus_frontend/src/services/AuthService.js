import api from "./api";
import { clearSession, readSessionUser, saveSession } from "./sessionStorage";

export const login = async (username, password) => {
  const response = await api.post("/api/auth/login", { username, password });
  const { token, username: name, role } = response.data;
  saveSession(token, { username: name, role });
  return response.data;
};

export const register = (payload) => api.post("/api/auth/register", payload);

export const logout = clearSession;

export const getCurrentUser = () => {
  const raw = readSessionUser();
  return raw ? JSON.parse(raw) : null;
};
