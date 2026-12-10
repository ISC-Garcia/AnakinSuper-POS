import axios from 'axios';

export const verificarCierrePendiente = async (idEmpleado) => {
    try {
        const response = await axios.get(`/caja/verificar-cierre-pendiente/${idEmpleado}`);
        return response.data;
    } catch (error) {
        return { bloqueado: false };
    }
};

export const obtenerSaldoDiario = async (idEmpleado) => {
    try {
        const response = await axios.get(`/caja/saldo/${idEmpleado}`);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al conectar con la caja");
    }
};

export const registrarOperacionCaja = async (idEmpleado, cantidad, nombreOperacion, fecha = null) => {
    try {
        const payload = {
            idEmpleado,
            cantidad,
            nombreOperacion
        };
        if (fecha) {
            payload.fecha = fecha;
        }
        const response = await axios.post(`/caja/operacion`, payload);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al registrar la operación");
    }
};

export const obtenerHistorialCaja = async (fechaInicio = '', fechaFin = '', busqueda = '') => {
    try {
        let url = '/caja/historial?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}&`;
        if (busqueda) url += `busqueda=${encodeURIComponent(busqueda)}`;
        const response = await axios.get(url);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al obtener el historial de movimientos de caja.");
    }
};

export const autorizarRfidCaja = async (uidTarjeta) => {
    try {
        const response = await axios.post('/caja/autorizar-rfid', { uidTarjeta });
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error en la verificación de tarjeta RFID.");
    }
};

export const descargarTicketCajaPdf = async (idOperacion) => {
    try {
        const response = await axios.get(`/caja/operacion/${idOperacion}/pdf`, { responseType: 'blob' });
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al generar comprobante de caja.");
    }
};

export const verificarAlertaCajas = async () => {
    try {
        const response = await axios.get('/caja/alerta-limite');
        return response.data;
    } catch (error) {
        return { excesoDetectado: false };
    }
};