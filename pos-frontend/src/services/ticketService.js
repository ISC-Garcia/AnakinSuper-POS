import axios from 'axios';

export const obtenerTickets = async (fechaInicio = '', fechaFin = '') => {
    try {
        let url = '/tickets?';
        if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
        if (fechaFin) url += `fechaFin=${fechaFin}`;
        const response = await axios.get(url);
        return response.data;
    } catch (error) {
        throw error;
    }
};

export const enviarTicketCorreo = async (idTicket, correo) => {
    try {
        const response = await axios.post(`/tickets/${idTicket}/enviar-correo`, { correo });
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al conectar con el servidor de correos.");
    }
};