import api from './axios';

export const runSqlQuery = (sql) => api.post('/sql/query', { sql }).then((r) => r.data);
export const runSqlTransaction = (sql) => api.post('/sql/transaction', { sql }).then((r) => r.data);
