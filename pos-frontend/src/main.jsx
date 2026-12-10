import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import axios from 'axios';
import './index.css';
import App from './App.jsx';
import { useAuthStore } from './store/authStore';

// Configuración global de la URL base
axios.defaults.baseURL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

axios.interceptors.request.use((config) => {
  const storage = localStorage.getItem('anakins-auth-storage');
  if (storage) {
    const { state } = JSON.parse(storage);
    if (state?.token) {
      config.headers.Authorization = `Bearer ${state.token}`;
    }
  }
  return config;
}, (error) => {
  return Promise.reject(error);
});

axios.interceptors.response.use(
  (response) => response,
  (error) => {
    // Únicamente el error 401 indica caducidad o invalidez del token JWT.
    // Un error 403 solo indica que el rol no posee acceso a ese recurso específico; no debe cerrar la sesión.
    if (error.response && error.response.status === 401) {
      const isAuthenticated = useAuthStore.getState().isAuthenticated;
      if (isAuthenticated) {
        useAuthStore.getState().logout();
        window.location.href = '/login?expired=true';
      }
    }
    return Promise.reject(error);
  }
);

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
      <App />
    </BrowserRouter>
  </StrictMode>,
);