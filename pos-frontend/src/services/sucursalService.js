import axios from 'axios';

export const obtenerConfiguracionSucursal = async () => {
    const response = await axios.get('/sucursal/configuracion');
    return response.data;
};

export const actualizarConfiguracionSucursal = async (config) => {
    const response = await axios.put('/sucursal/configuracion', config);
    return response.data;
};

export const obtenerRedesPermitidas = async () => {
    const response = await axios.get('/sucursal/redes');
    return response.data;
};

export const registrarRedPermitida = async (red) => {
    const response = await axios.post('/sucursal/redes', red);
    return response.data;
};

export const actualizarRedPermitida = async (id, red) => {
    const response = await axios.put(`/sucursal/redes/${id}`, red);
    return response.data;
};

export const eliminarRedPermitida = async (id) => {
    const response = await axios.delete(`/sucursal/redes/${id}`);
    return response.data;
};

export const obtenerIpActual = async () => {
    const response = await axios.get('/sucursal/ip-actual');
    return response.data;
};