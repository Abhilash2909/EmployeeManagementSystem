import api from "./api";

const RESOURCE = "/api/employees";

// params: { pageNo, pageSize, sortBy, sortDir, keyword, departmentId, status }
export const listEmployees = (params = {}, signal) =>
  api.get(RESOURCE, { params, signal });

export const createEmployee = (employee) => api.post(RESOURCE, employee);

export const getEmployee = (employeeId) => api.get(`${RESOURCE}/${employeeId}`);

export const updateEmployee = (employeeId, employee) =>
  api.put(`${RESOURCE}/${employeeId}`, employee);

export const deleteEmployee = (employeeId) =>
  api.delete(`${RESOURCE}/${employeeId}`);
