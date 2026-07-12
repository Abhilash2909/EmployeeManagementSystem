import api from "./api";

const TOKEN_KEY = "ems_token";
const USER_KEY = "ems_user";

export const login = async (username, password) => {
  const response = await api.post("/api/auth/login", { username, password });
  const { token, username: name, role } = response.data;
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify({ username: name, role }));
  return response.data;
};

export const register = (payload) => api.post("/api/auth/register", payload);

export const logout = () => {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
};

export const getCurrentUser = () => {
  const raw = localStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
};

export const getToken = () => localStorage.getItem(TOKEN_KEY);

export const isAuthenticated = () => !!getToken();
