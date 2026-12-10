import { useEffect, useRef } from 'react';
import { useAuthStore } from '../store/authStore';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';

export const useIdleTimer = (timeoutEnMinutos = 2) => {
    const { isAuthenticated, logout } = useAuthStore();
    const navigate = useNavigate();
    const timerRef = useRef(null);

    const resetTimer = () => {
        if (timerRef.current) clearTimeout(timerRef.current);
        
        if (isAuthenticated) {
            timerRef.current = setTimeout(() => {
                logout();
                toast.error("Sesión cerrada por inactividad de seguridad.", { duration: 5000 });
                navigate('/login');
            }, timeoutEnMinutos * 60 * 1000); // Convierte minutos a ms
        }
    };

    useEffect(() => {
        // Escuchamos eventos de actividad en el sistema POS
        const eventos = ['mousemove', 'keydown', 'click', 'scroll', 'touchstart'];

        if (isAuthenticated) {
            resetTimer(); // Iniciar temporizador
            eventos.forEach(event => window.addEventListener(event, resetTimer));
        }

        return () => {
            if (timerRef.current) clearTimeout(timerRef.current);
            eventos.forEach(event => window.removeEventListener(event, resetTimer));
        };
    }, [isAuthenticated]);
};