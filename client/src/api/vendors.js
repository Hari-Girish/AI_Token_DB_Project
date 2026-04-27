import api from './axios';

export const getVendors = () => api.get('/vendors').then((r) => r.data);
export const createVendor = (d) => api.post('/vendors', d);
export const updateVendor = (id, d) => api.put(`/vendors/${id}`, d);
export const deleteVendor = (id) => api.delete(`/vendors/${id}`);
