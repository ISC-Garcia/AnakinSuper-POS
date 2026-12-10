import axios from 'axios';

export const obtenerDatosDashboard = async (fechaInicio = '', fechaFin = '') => {
    try {
        let url = '/dashboard?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}`;
        
        const response = await axios.get(url);
        return response.data;
    } catch (error) {
        console.error("Error al obtener los datos del dashboard:", error);
        throw error;
    }
};

export const obtenerModelosAnaliticos = async () => {
    try {
        const response = await axios.get('/dashboard/inteligencia');
        return response.data;
    } catch (error) {
        throw error;
    }
};

export const obtenerReporteGanancias = async (fechaInicio = '', fechaFin = '') => {
    try {
        let url = '/reportes/ganancias?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}`;
        const response = await axios.get(url);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al obtener el reporte de rentabilidad.");
    }
};

export const descargarReporteGananciasExcel = async (fechaInicio = '', fechaFin = '') => {
    try {
        let url = '/reportes/ganancias/excel?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}`;
        const response = await axios.get(url, { responseType: 'blob' });
        return response.data;
    } catch (error) {
        throw new Error("Error al exportar archivo Excel de ganancias.");
    }
};

export const descargarReporteGananciasPdf = async (fechaInicio = '', fechaFin = '') => {
    try {
        let url = '/reportes/ganancias/pdf?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}`;
        const response = await axios.get(url, { responseType: 'blob' });
        return response.data;
    } catch (error) {
        throw new Error("Error al exportar documento PDF de ganancias.");
    }
};