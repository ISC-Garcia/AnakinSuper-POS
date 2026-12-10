import axios from 'axios';

const API_URL = '/ventas';

export const registrarVenta = async (ventaData) => {
    try {
        const response = await axios.post(API_URL, ventaData);
        return response.data; // Retorna el Ticket generado y sus detalles
    } catch (error) {
        // Extraemos el mensaje de error de Spring Boot (Ej: "ALERTA DE SEGURIDAD: El producto X expiró")
        if (error.response && error.response.data) {
            throw new Error(error.response.data);
        }
        throw new Error("Error al conectar con el servidor para registrar la venta.");
    }
};