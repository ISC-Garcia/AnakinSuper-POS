import React, { useState, useEffect } from 'react';
import { X, Loader2 } from 'lucide-react';
import { crearProveedor, actualizarProveedor, obtenerProveedores } from '../../services/proveedorService';
import { obtenerClientes } from '../../services/clienteService';
import { obtenerEmpleados } from '../../services/empleadoService';
import toast from 'react-hot-toast';
import styles from '../ui/ModalForm.module.css';

const ModalProveedor = ({ isOpen, onClose, alGuardar, proveedorToEdit }) => {
    const estadoInicial = { nombre: '', apellidoPaterno: '', apellidoMaterno: '', numeroTelefono: '', correo: '' };
    const [formData, setFormData] = useState(estadoInicial);
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        setFormData(proveedorToEdit ? proveedorToEdit : estadoInicial);
        setLoading(false);
    }, [proveedorToEdit, isOpen]);

    if (!isOpen) return null;

    const handleChange = (e) => {
        let { name, value } = e.target;
        if (name === 'numeroTelefono') value = value.replace(/\D/g, '').slice(0, 10);
        if (['nombre', 'apellidoPaterno', 'apellidoMaterno'].includes(name)) value = value.replace(/[^a-zA-ZÀ-ÿ\s]/g, '');
        if (name === 'correo') value = value.toLowerCase().replace(/\s/g, '');

        setFormData({ ...formData, [name]: value });
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (loading) return;

        const datosLimpios = {
            nombre: formData.nombre ? formData.nombre.trim() : '',
            apellidoPaterno: formData.apellidoPaterno ? formData.apellidoPaterno.trim() : '',
            apellidoMaterno: formData.apellidoMaterno ? formData.apellidoMaterno.trim() : '',
            correo: formData.correo ? formData.correo.trim().toLowerCase() : '',
            numeroTelefono: formData.numeroTelefono ? formData.numeroTelefono.trim() : ''
        };

        if (!datosLimpios.nombre) {
            return toast.error("El nombre comercial o representante no puede estar vacío ni contener solo espacios.");
        }
        if (!datosLimpios.apellidoPaterno) {
            return toast.error("El apellido paterno no puede estar vacío ni contener solo espacios.");
        }
        if (!datosLimpios.numeroTelefono) {
            return toast.error("El número de teléfono no puede estar vacío ni contener solo espacios.");
        }
        if (!datosLimpios.correo) {
            return toast.error("El correo electrónico no puede estar vacío ni contener solo espacios.");
        }

        if (proveedorToEdit) {
            const noHuboCambios =
                datosLimpios.nombre === proveedorToEdit.nombre &&
                datosLimpios.apellidoPaterno === proveedorToEdit.apellidoPaterno &&
                datosLimpios.apellidoMaterno === (proveedorToEdit.apellidoMaterno || '') &&
                datosLimpios.numeroTelefono === proveedorToEdit.numeroTelefono &&
                datosLimpios.correo === proveedorToEdit.correo;

            if (noHuboCambios) {
                toast.success("No es necesario actualizar, los datos no cambiaron.");
                onClose();
                return;
            }
        }

        const regexNombre = /^[a-zA-ZÀ-ÿ\s]{2,50}$/;
        const regexTelefono = /^\d{10}$/;
        const regexCorreo = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;

        if (!regexNombre.test(datosLimpios.nombre) || !regexNombre.test(datosLimpios.apellidoPaterno)) {
            return toast.error("El nombre y apellido paterno solo deben contener letras (mínimo 2 caracteres).");
        }
        if (datosLimpios.apellidoMaterno && !regexNombre.test(datosLimpios.apellidoMaterno)) {
            return toast.error("El apellido materno solo debe contener letras si se especifica.");
        }
        if (!regexTelefono.test(datosLimpios.numeroTelefono)) {
            return toast.error("El número de teléfono debe contener exactamente 10 dígitos numéricos.");
        }
        if (!regexCorreo.test(datosLimpios.correo)) {
            return toast.error("Por favor, introduzca un correo electrónico válido (ej. proveedor@empresa.com).");
        }

        setLoading(true);

        try {
            const [clientes, empleados, proveedores] = await Promise.all([
                obtenerClientes(),
                obtenerEmpleados(),
                obtenerProveedores()
            ]);

            const emailRepetido =
                clientes.some(c => c.correo === datosLimpios.correo) ||
                empleados.some(e => e.correo === datosLimpios.correo) ||
                proveedores.some(p => p.correo === datosLimpios.correo && p.idProveedor !== proveedorToEdit?.idProveedor);

            const telefonoRepetido =
                clientes.some(c => c.numeroTelefono === datosLimpios.numeroTelefono) ||
                proveedores.some(p => p.numeroTelefono === datosLimpios.numeroTelefono && p.idProveedor !== proveedorToEdit?.idProveedor);

            if (emailRepetido) {
                setLoading(false);
                return toast.error("Operación denegada: El correo ya está registrado por un cliente, colaborador u otro proveedor.");
            }

            if (telefonoRepetido) {
                setLoading(false);
                return toast.error("Operación denegada: El teléfono ya está registrado por un cliente u otro proveedor.");
            }

            if (proveedorToEdit) {
                await actualizarProveedor(proveedorToEdit.idProveedor, datosLimpios);
                toast.success("Proveedor actualizado exitosamente.");
            } else {
                await crearProveedor(datosLimpios);
                toast.success("Proveedor registrado exitosamente. Notificación formal enviada a su correo.");
            }
            alGuardar();
            onClose();
            setFormData(estadoInicial);
        } catch (error) {
            toast.error(error.response?.data || "Error al procesar la solicitud.");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={`${styles.modalContainer} ${styles.maxWidthXl}`}>
                <div className={styles.modalHeader}>
                    <h2 className={styles.modalTitle}>{proveedorToEdit ? 'Editar Proveedor' : 'Registrar Nuevo Proveedor'}</h2>
                    <button onClick={onClose} disabled={loading} className={styles.btnClose}>
                        <X size={24} />
                    </button>
                </div>

                <form onSubmit={handleSubmit} className={styles.modalBody}>
                    <div className={styles.grid3}>
                        <div className="input-group">
                            <label>Nombre Comercial / Repr. *</label>
                            <input
                                required
                                type="text"
                                name="nombre"
                                value={formData.nombre}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="Ej. Distribuidora Central"
                            />
                        </div>
                        <div className="input-group">
                            <label>Apellido Paterno *</label>
                            <input
                                required
                                type="text"
                                name="apellidoPaterno"
                                value={formData.apellidoPaterno}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="Ej. Sánchez"
                            />
                        </div>
                        <div className="input-group">
                            <label>Apellido Materno</label>
                            <input
                                type="text"
                                name="apellidoMaterno"
                                value={formData.apellidoMaterno || ''}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="Ej. Morales"
                            />
                        </div>
                    </div>

                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Teléfono Celular (10 dígitos) *</label>
                            <input
                                required
                                type="text"
                                maxLength="10"
                                placeholder="10 dígitos numéricos"
                                name="numeroTelefono"
                                value={formData.numeroTelefono}
                                onChange={handleChange}
                                disabled={loading}
                            />
                        </div>
                        <div className="input-group">
                            <label>Correo Electrónico *</label>
                            <input
                                required
                                type="email"
                                placeholder="contacto@empresa.com"
                                name="correo"
                                value={formData.correo}
                                onChange={handleChange}
                                disabled={loading}
                            />
                        </div>
                    </div>

                    <div className={styles.footerActions}>
                        <button type="button" onClick={onClose} disabled={loading} className={styles.btnCancel}>
                            Cancelar
                        </button>
                        <button type="submit" disabled={loading} className={styles.btnSubmit}>
                            {loading ? (
                                <span style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <Loader2 size={16} className="animate-spin" /> Guardando...
                                </span>
                            ) : (
                                proveedorToEdit ? 'Guardar Cambios' : 'Registrar Proveedor'
                            )}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default ModalProveedor;