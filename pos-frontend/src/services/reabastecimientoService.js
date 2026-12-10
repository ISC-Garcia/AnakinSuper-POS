import axios from 'axios';

export const obtenerSugerenciasReabastecimiento = async (diasCobertura = 7, diasAnalisis = 30) => {
    try {
        const response = await axios.get(`/reabastecimiento/sugerencias?diasCobertura=${diasCobertura}&diasAnalisis=${diasAnalisis}`);
        return response.data;
    } catch (error) {
        throw new Error(error.response?.data || "Error al obtener sugerencias de reabastecimiento.");
    }
};