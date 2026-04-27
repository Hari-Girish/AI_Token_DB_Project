import api from './axios';

export const getPlans = () => api.get('/plans').then((r) => r.data);
export const createPlan = (d) => api.post('/plans', d);
export const updatePlan = (id, d) => api.put(`/plans/${id}`, d);
export const deletePlan = (id) => api.delete(`/plans/${id}`);
