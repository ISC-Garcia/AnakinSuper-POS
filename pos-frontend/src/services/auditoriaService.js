import axios from 'axios';

export const obtenerBitacoraAuditoria = async (filtros = {}) => {
    try {
        const { fechaInicio = '', fechaFin = '', modulo = '', accion = '', idEmpleado = '', busqueda = '' } = filtros;
        const params = new URLSearchParams();
        if (fechaInicio) params.append('fechaInicio', fechaInicio);
        if (fechaFin) params.append('fechaFin', fechaFin);
        if (modulo) params.append('modulo', modulo);
        if (accion) params.append('accion', accion);
        if (idEmpleado) params.append('idEmpleado', idEmpleado);
        if (busqueda) params.append('busqueda', busqueda);

        const response = await axios.get(`/auditoria?${params.toString()}`);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al obtener la bitácora de auditoría.");
    }
};

export const exportarBitacoraExcel = async (filtros = {}) => {
    try {
        const { fechaInicio = '', fechaFin = '', modulo = '', accion = '', idEmpleado = '', busqueda = '' } = filtros;
        const params = new URLSearchParams();
        if (fechaInicio) params.append('fechaInicio', fechaInicio);
        if (fechaFin) params.append('fechaFin', fechaFin);
        if (modulo) params.append('modulo', modulo);
        if (accion) params.append('accion', accion);
        if (idEmpleado) params.append('idEmpleado', idEmpleado);
        if (busqueda) params.append('busqueda', busqueda);

        const response = await axios.get(`/auditoria/exportar/excel?${params.toString()}`, {
            responseType: 'blob'
        });
        return response.data;
    } catch (error) {
        throw new Error("Error al exportar la bitácora de auditoría a Excel.");
    }
};