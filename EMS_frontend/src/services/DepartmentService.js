import api from "./api";

const RESOURCE = "/api/departments";

export const listDepartments = () => api.get(RESOURCE);

export const createDepartment = (department) => api.post(RESOURCE, department);

export const getDepartment = (id) => api.get(`${RESOURCE}/${id}`);

export const updateDepartment = (id, department) =>
  api.put(`${RESOURCE}/${id}`, department);

export const deleteDepartment = (id) => api.delete(`${RESOURCE}/${id}`);
