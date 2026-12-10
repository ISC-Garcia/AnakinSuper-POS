/// ARCHIVO: src/components/clientes/ModalCliente.jsx ///
import React, { useState, useEffect } from 'react';
import { X, CreditCard } from 'lucide-react';
import { crearCliente, actualizarCliente } from '../../services/clienteService';
import toast from 'react-hot-toast';
import styles from '../ui/ModalForm.module.css';

const ModalCliente = ({ isOpen, onClose, alGuardar, clienteToEdit }) => {
    const estadoInicial = { nombre: '', apellidoPaterno: '', apellidoMaterno: '', numeroTelefono: '', correo: '', uidTarjeta: '' };
    const [formData, setFormData] = useState(estadoInicial);
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        if (clienteToEdit) {
            // Limpiamos el campo RFID visualmente para evitar mandar el hash de regreso
            setFormData({ ...clienteToEdit, uidTarjeta: '' });
        } else {
            setFormData(estadoInicial);
        }
        setLoading(false);
    }, [clienteToEdit, isOpen]);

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
            ...formData,
            nombre: formData.nombre.trim(),
            apellidoPaterno: formData.apellidoPaterno.trim(),
            apellidoMaterno: formData.apellidoMaterno?.trim() || '',
            correo: formData.correo.trim()
        };

        // 1. Verificación de "Sin Cambios" en el Front
        if (clienteToEdit) {
            const noHuboCambios =
                datosLimpios.nombre === clienteToEdit.nombre &&
                datosLimpios.apellidoPaterno === clienteToEdit.apellidoPaterno &&
                datosLimpios.apellidoMaterno === (clienteToEdit.apellidoMaterno || '') &&
                datosLimpios.numeroTelefono === clienteToEdit.numeroTelefono &&
                datosLimpios.correo === clienteToEdit.correo &&
                (!datosLimpios.uidTarjeta || datosLimpios.uidTarjeta.trim() === '');

            if (noHuboCambios) {
                toast.success("No es necesario modificar, los datos no cambiaron.");
                return;
            }
        }

        if (!datosLimpios.nombre || !datosLimpios.apellidoPaterno) {
            return toast.error("Todos los campos de nombre son obligatorios y no pueden ser solo espacios.");
        }

        if (!datosLimpios.correo) {
            return toast.error("El correo electrónico es obligatorio.");
        }

        const regexNombre = /^[a-zA-ZÀ-ÿ\s]{2,50}$/;
        const regexTelefono = /^\d{10}$/;
        const regexCorreo = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.(com|net|org|mx|es|edu|gov|io|info|biz)$/i;

        if (!regexNombre.test(datosLimpios.nombre) || !regexNombre.test(datosLimpios.apellidoPaterno)) {
            return toast.error("Los nombres y apellidos solo deben contener letras (mín. 2 caracteres).");
        }
        if (!regexTelefono.test(datosLimpios.numeroTelefono)) {
            return toast.error("El número de celular debe contener exactamente 10 dígitos numéricos.");
        }
        if (!regexCorreo.test(datosLimpios.correo)) {
            return toast.error("Por favor, introduzca un correo electrónico válido.");
        }

        setLoading(true);
        try {
            if (clienteToEdit) {
                await actualizarCliente(clienteToEdit.idCliente, datosLimpios);
                toast.success("Cliente actualizado exitosamente");
            } else {
                await crearCliente(datosLimpios);
                toast.success("Cliente registrado exitosamente");
            }
            alGuardar();
            onClose();
        } catch (error) {
            toast.error(error.response?.data || "Error al procesar la solicitud.");
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={`${styles.modalContainer} ${styles.maxWidth2xl}`}>
                <div className={styles.modalHeader}>
                    <h2 className={styles.modalTitle}>{clienteToEdit ? 'Editar Cliente' : 'Registrar Nuevo Cliente'}</h2>
                    <button onClick={onClose} disabled={loading} className={styles.btnClose}><X size={24} /></button>
                </div>

                <form onSubmit={handleSubmit} className={styles.modalBody}>
                    <div className={styles.grid3}>
                        <div className="input-group">
                            <label>Nombre(s)</label>
                            <input required type="text" name="nombre" value={formData.nombre} onChange={handleChange} disabled={loading} />
                        </div>
                        <div className="input-group">
                            <label>Apellido Paterno</label>
                            <input required type="text" name="apellidoPaterno" value={formData.apellidoPaterno} onChange={handleChange} disabled={loading} />
                        </div>
                        <div className="input-group">
                            <label>Apellido Materno</label>
                            <input type="text" name="apellidoMaterno" value={formData.apellidoMaterno || ''} onChange={handleChange} disabled={loading} />
                        </div>
                    </div>

                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Teléfono Celular (10 dígitos)</label>
                            <input required type="text" maxLength="10" name="numeroTelefono" value={formData.numeroTelefono} onChange={handleChange} disabled={loading} />
                        </div>
                        <div className="input-group">
                            <label>Correo Electrónico (Obligatorio)</label>
                            <input required type="email" name="correo" value={formData.correo} onChange={handleChange} placeholder="ejemplo@gmail.com" disabled={loading} />
                        </div>
                    </div>

                    <div className={styles.rfidBox}>
                        <div className={styles.rfidHeader}>
                            <CreditCard size={18} />
                            <label>Vincular Tarjeta RFID (Monedero)</label>
                        </div>
                        <p className={styles.rfidText}>Haga clic en el campo inferior y escanee la tarjeta física del cliente para vincularla automáticamente.</p>
                        <input
                            type="password"
                            name="uidTarjeta"
                            placeholder={clienteToEdit ? "Dejar vacío para conservar tarjeta actual..." : "Escanee la tarjeta RFID aquí..."}
                            value={formData.uidTarjeta || ''}
                            onChange={(e) => setFormData({ ...formData, uidTarjeta: e.target.value })}
                            className={styles.rfidInput}
                            disabled={loading}
                        />
                    </div>

                    <div className={styles.footerActions}>
                        <button type="button" onClick={onClose} disabled={loading} className={styles.btnCancel}>Cancelar</button>
                        <button type="submit" disabled={loading} className={styles.btnSubmit}>
                            {loading ? 'Procesando...' : (clienteToEdit ? 'Guardar Cambios' : 'Registrar Cliente')}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};
export default ModalCliente;