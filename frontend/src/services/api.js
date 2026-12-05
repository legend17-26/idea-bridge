import axios from 'axios';

// Defaults to relative '/api' so requests work seamlessly through Vite's proxy
// in both GitHub Codespaces forwarded URLs and local development.
// Optionally override with VITE_API_BASE_URL if calling a separate backend URL directly.
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true,
});

export async function getBackendHealth() {
  const response = await apiClient.get('/health');
  return response.data;
}

export default apiClient;
