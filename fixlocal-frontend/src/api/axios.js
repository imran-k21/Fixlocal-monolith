import axios from "axios";

const BASE_URL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
const api = axios.create({ baseURL: `${BASE_URL}/api/v1` });

api.interceptors.request.use((config) => {
  try {
    const stored = localStorage.getItem("fixlocal_auth");
    if (stored) {
      const { token } = JSON.parse(stored);
      if (token) config.headers.Authorization = `Bearer ${token}`;
    }
  } catch {
    localStorage.removeItem("fixlocal_auth");
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || "";
    if (status === 401 && !url.includes("/auth/login") && !url.includes("/auth/register")) {
      window.dispatchEvent(new Event("fixlocal:unauthorized"));
    }
    return Promise.reject(error);
  }
);

export default api;
