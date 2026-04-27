import api from './axios';

export const getPersonalUsers = () => api.get('/personal-users').then((r) => r.data);
export const createPersonalUser = (d) => api.post('/personal-users', d);
export const updatePersonalUser = (ssn, d) => api.put(`/personal-users/${ssn}`, d);
export const deletePersonalUser = (ssn) => api.delete(`/personal-users/${ssn}`);
