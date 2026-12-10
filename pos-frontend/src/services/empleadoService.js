import axios from 'axios';

export const obtenerEmpleados = async () => {
    try {
        const response = await axios.get('/empleados');
        return response.data;
    } catch (error) {
        console.error("Error al obtener empleados:", error);
        throw error;
    }
};

export const obtenerEmpleadoPorId = async (id) => {
    try {
        const response = await axios.get(`/empleados/${id}`);
        return response.data;
    } catch (error) {
        return null;
    }
};

export const crearEmpleado = async (empleadoData) => {
    try {
        const response = await axios.post('/empleados', empleadoData);
        return response.data;
    } catch (error) {
        if (error.response && error.response.data) {
            throw new Error(error.response.data);
        }
        throw new Error("Error al crear el empleado.");
    }
};

export const actualizarEmpleado = async (id, empleadoData) => {
    try {
        const response = await axios.put(`/empleados/${id}`, empleadoData);
        return response.data;
    } catch (error) {
        if (error.response && error.response.data) {
            throw new Error(error.response.data);
        }
        throw new Error("Error al actualizar el empleado.");
    }
};

export const restablecerContrasena = async (id) => {
    try {
        const response = await axios.post(`/empleados/${id}/reset-password`);
        return response.data;
    } catch (error) {
        if (error.response && error.response.data) {
            const data = error.response.data;
            throw new Error(typeof data === 'string' ? data : (data.mensaje || "Error al restablecer contraseña."));
        }
        throw new Error("No se pudo conectar con el servidor para restablecer la contraseña.");
    }
};

export const eliminarEmpleado = async (id) => {
    try {
        const response = await axios.delete(`/empleados/${id}`);
        return response.data;
    } catch (error) {
        throw new Error("No se puede eliminar el empleado porque tiene registros (Ventas/Cortes) asociados.");
    }
};

export const buscarEmpleadoPorTarjeta = async (uid) => {
    try {
        const response = await axios.get(`/empleados/tarjeta/${uid}`);
        return response.data;
    } catch (error) {
        return null;
    }
};