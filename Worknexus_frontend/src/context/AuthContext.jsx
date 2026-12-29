import PropTypes from "prop-types";
import { createContext, useContext, useState, useCallback } from "react";
import * as AuthService from "../services/AuthService";

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => AuthService.getCurrentUser());

  const login = useCallback(async (username, password) => {
    await AuthService.login(username, password);
    setUser(AuthService.getCurrentUser());
  }, []);

  const logout = useCallback(() => {
    AuthService.logout();
    setUser(null);
  }, []);

  const value = {
    user,
    isAuthenticated: !!user,
    // Backend roles look like ROLE_ADMIN; expose a clean helper
    hasRole: (role) => user?.role === `ROLE_${role}` || user?.role === role,
    isAdmin: user?.role === "ROLE_ADMIN",
    isManager: user?.role === "ROLE_MANAGER",
    login,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

// eslint-disable-next-line react-refresh/only-export-components
export const useAuth = () => {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within an AuthProvider");
  }
  return ctx;
};

AuthProvider.propTypes = {
  children: PropTypes.node.isRequired,
};
