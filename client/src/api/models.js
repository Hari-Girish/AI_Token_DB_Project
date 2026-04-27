import api from './axios';

export const getModels = () => api.get('/models').then((r) => r.data);
export const createModel = (d) => api.post('/models', d);
export const updateModel = (id, d) => api.put(`/models/${id}`, d);
export const deleteModel = (id) => api.delete(`/models/${id}`);
