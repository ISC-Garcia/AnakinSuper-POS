import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import axios from 'axios';

export const useAuthStore = create(
    persist(
        (set) => ({
            usuario: null,
            token: null,
            isAuthenticated: false,
            error: null,

            login: async (idEmpleado, contrasena) => {
                try {
                    const response = await axios.post('/auth/login', { idEmpleado, contrasena });
                    const data = response.data;
                    set({ 
                        usuario: data, 
                        token: data.sessionToken, 
                        isAuthenticated: true, 
                        error: null 
                    });
                    return true;
                } catch (err) {
                    set({ error: err.response?.data || "Error de conexión o credenciales inválidas" });
                    return false;
                }
            },

            clearError: () => set({ error: null }),

            logout: () => {
                set({ usuario: null, token: null, isAuthenticated: false, error: null });
            }
        }),
        {
            name: 'anakins-auth-storage',
        }
    )
);