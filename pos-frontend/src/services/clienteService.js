import axios from 'axios';

export const obtenerClientes = async () => {
    const response = await axios.get('/clientes');
    return response.data;
};

export const obtenerClientePorId = async (id) => {
    try {
        const response = await axios.get(`/clientes/${id}`);
        return response.data;
    } catch (error) {
        return null;
    }
};

export const buscarClientePorTarjeta = async (uid) => {
    try {
        const response = await axios.get(`/clientes/tarjeta/${uid}`);
        return response.data;
    } catch (error) {
        return null;
    }
};

export const crearCliente = async (clienteData) => {
    const response = await axios.post('/clientes', clienteData);
    return response.data;
};

export const actualizarCliente = async (id, clienteData) => {
    const response = await axios.put(`/clientes/${id}`, clienteData);
    return response.data;
};