import api from './axios';

export const getEmployees = () => api.get('/employees').then((r) => r.data);
export const createEmployee = (d) => api.post('/employees', d);
export const logPrompt = (d) => api.post('/employees/log-prompt', d);
export const updateEmployee = (ssn, d) => api.put(`/employees/${ssn}`, d);
export const deleteEmployee = (ssn) => api.delete(`/employees/${ssn}`);
