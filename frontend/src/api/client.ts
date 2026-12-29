import axios from "axios";

export const TOKEN_KEY = "roamly_token";

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api",

  timeout: 10000,

  headers: {
    "Content-Type": "application/json",
  },
});

// Request Interceptor
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem(TOKEN_KEY);

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },

  (error) => Promise.reject(error),
);

// Response Interceptor
apiClient.interceptors.response.use(
  (response) => response,

  (error) => {
    if (error.response?.status === 401) {
      const token = localStorage.getItem(TOKEN_KEY);

      if (token) {
        localStorage.removeItem(TOKEN_KEY);

        window.dispatchEvent(new Event("roamly:unauthorized"));
      }
    }

    return Promise.reject(error);
  },
);

export default apiClient;
