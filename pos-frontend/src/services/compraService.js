import axios from 'axios';

export const obtenerCompras = async () => {
    try {
        const response = await axios.get('/compras');
        return response.data;
    } catch (error) {
        console.error("Error al obtener las compras:", error);
        throw error;
    }
};

export const registrarCompra = async (compraData) => {
    try {
        const response = await axios.post('/compras', compraData);
        return response.data;
    } catch (error) {
        if (error.response && error.response.data) {
            throw new Error(error.response.data);
        }
        throw new Error("Error al conectar con el servidor para registrar la compra.");
    }
};