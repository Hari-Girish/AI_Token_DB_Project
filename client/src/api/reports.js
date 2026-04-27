import api from './axios';
export const getSummary = () => api.get('/reports/summary').then(r => r.data);
export const getEmployeeSpend = (params) => api.get('/reports/employee-spend', { params }).then(r => r.data);
export const getTopEmployee = (params) => api.get('/reports/top-employee', { params }).then(r => r.data);
export const getDepartmentTokens = (params) => api.get('/reports/department-tokens', { params }).then(r => r.data);
export const getTopModel = (params) => api.get('/reports/top-model', { params }).then(r => r.data);
export const getVendorDistribution = () => api.get('/reports/vendor-distribution').then(r => r.data);
export const getModelLeaderboard = () => api.get('/reports/model-leaderboard').then(r => r.data);
