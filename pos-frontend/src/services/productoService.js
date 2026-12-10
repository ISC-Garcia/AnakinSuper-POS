import axios from 'axios';

export const obtenerProductos = async () => {
    const response = await axios.get('/productos');
    return response.data;
};

export const buscarProductoPorCodigo = async (codigoBarras) => {
    const response = await axios.get(`/productos/codigo/${codigoBarras}`);
    return response.data;
};

export const crearProducto = async (productoData) => {
    const response = await axios.post('/productos', productoData);
    return response.data;
};

export const actualizarProducto = async (id, productoData) => {
    const response = await axios.put(`/productos/${id}`, productoData);
    return response.data;
};

export const eliminarProducto = async (id) => {
    const response = await axios.delete(`/productos/${id}`);
    return response.data;
};

export const obtenerProductosBajoStock = async () => {
    try {
        const response = await axios.get('/productos/bajo-stock');
        return response.data;
    } catch (error) {
        console.error("Error al obtener productos con bajo stock:", error);
        return [];
    }
};

export const obtenerProductosProximosACaducar = async () => {
    try {
        const response = await axios.get('/productos/caducidad');
        return response.data;
    } catch (error) {
        console.error("Error al obtener productos próximos a caducar:", error);
        return [];
    }
};

export const obtenerLotesPorProducto = async (idProducto) => {
    try {
        const response = await axios.get(`/productos/${idProducto}/lotes`);
        return response.data;
    } catch (error) {
        console.error("Error al obtener los lotes:", error);
        return [];
    }
};