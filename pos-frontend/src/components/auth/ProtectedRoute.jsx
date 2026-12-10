import React from 'react';
import { Navigate, Outlet } from 'react-router-dom';
import { useAuthStore } from '../../store/authStore';

const ProtectedRoute = ({ rolesPermitidos = [], requierePermisoEspecial = false }) => {
    const { isAuthenticated, usuario } = useAuthStore();

    if (!isAuthenticated) {
        return <Navigate to="/login" replace />;
    }

    const rolUsuario = usuario?.tipo;
    const esGerente = rolUsuario === 'Gerente';
    const tienePermisoS = usuario?.permisos === 'S' || usuario?.permisos === 's';

    // Gerente siempre tiene acceso total si su rol está admitido
    if (rolesPermitidos.includes('Gerente') && esGerente) {
        return <Outlet />;
    }

    // Verificar si el rol base tiene acceso a la ruta
    if (!rolesPermitidos.includes(rolUsuario)) {
        return <Navigate to="/" replace />;
    }

    // Si la ruta requiere permisos administrativos avanzados y el Encargado no tiene 'S'
    if (rolUsuario === 'Encargado' && requierePermisoEspecial && !tienePermisoS) {
        return <Navigate to="/" replace />;
    }

    return <Outlet />;
};

export default ProtectedRoute;