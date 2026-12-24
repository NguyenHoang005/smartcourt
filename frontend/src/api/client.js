import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

const client = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

client.interceptors.request.use((config) => {
  const token = localStorage.getItem('smartcourt_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

client.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const payload = error.response?.data;
    if (error.response?.status === 401 && localStorage.getItem('smartcourt_token')) {
      localStorage.removeItem('smartcourt_token');
    }

    let message = payload?.message || 'Không thể kết nối đến máy chủ';
    if (payload?.data && typeof payload.data === 'object') {
      const details = Object.values(payload.data).join('; ');
      if (details) message = details;
    }

    return Promise.reject(new Error(message));
  }
);

export default client;
