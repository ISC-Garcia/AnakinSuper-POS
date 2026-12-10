import axios from 'axios';

export const obtenerProveedores = async () => {
    const response = await axios.get('/proveedores');
    return response.data;
};

export const obtenerProveedorPorId = async (id) => {
    try {
        const response = await axios.get(`/proveedores/${id}`);
        return response.data;
    } catch (error) {
        return null;
    }
};

export const crearProveedor = async (proveedorData) => {
    const response = await axios.post('/proveedores', proveedorData);
    return response.data;
};

export const actualizarProveedor = async (id, proveedorData) => {
    const response = await axios.put(`/proveedores/${id}`, proveedorData);
    return response.data;
};

export const eliminarProveedor = async (id) => {
    const response = await axios.delete(`/proveedores/${id}`);
    return response.data;
};