import api from './axios';

export const getCompanies = () => api.get('/companies').then((r) => r.data);
export const createCompany = (d) => api.post('/companies', d);
export const onboardCompany = (d) => api.post('/companies/onboard', d);
export const updateCompany = (id, d) => api.put(`/companies/${id}`, d);
export const deleteCompany = (id) => api.delete(`/companies/${id}`);
