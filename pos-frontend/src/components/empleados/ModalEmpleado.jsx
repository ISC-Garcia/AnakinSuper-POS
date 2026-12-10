import React, { useState, useEffect } from 'react';
import { X } from 'lucide-react';
import { crearEmpleado, actualizarEmpleado } from '../../services/empleadoService';
import { useAuthStore } from '../../store/authStore';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import styles from '../ui/ModalForm.module.css';

const ModalEmpleado = ({ isOpen, onClose, alGuardar, empleadoToEdit }) => {
    const { usuario } = useAuthStore();
    const esGerente = usuario?.tipo === 'Gerente';

    const estadoInicial = {
        nombre: '',
        apellidoPaterno: '',
        apellidoMaterno: '',
        tipo: 'Empleado',
        permisos: 'N',
        correo: '',
        activo: '1',
        uidTarjeta: ''
    };

    const [formData, setFormData] = useState(estadoInicial);
    const [loading, setLoading] = useState(false);

    useEffect(() => {
        if (empleadoToEdit) {
            const rfidLimpio = empleadoToEdit.uidTarjeta?.length > 15 ? '' : (empleadoToEdit.uidTarjeta || '');
            setFormData({ ...empleadoToEdit, uidTarjeta: rfidLimpio });
        } else {
            setFormData(estadoInicial);
        }
        setLoading(false);
    }, [empleadoToEdit, isOpen]);

    if (!isOpen) return null;

    const handleChange = (e) => {
        let { name, value } = e.target;
        if (['nombre', 'apellidoPaterno', 'apellidoMaterno'].includes(name)) value = value.replace(/[^a-zA-ZÀ-ÿ\s]/g, '');
        if (name === 'correo') value = value.toLowerCase().replace(/\s/g, '');

        if (name === 'tipo' && value === 'Empleado') {
            setFormData({ ...formData, [name]: value, uidTarjeta: '' });
            return;
        }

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

        if (!esGerente) {
            if (datosLimpios.tipo === 'Gerente') {
                return toast.error("Solo un Gerente puede crear o promover a otro Gerente.");
            }
            if (datosLimpios.permisos === 'S' && (!empleadoToEdit || empleadoToEdit.permisos !== 'S')) {
                return toast.error("Solo un Gerente puede otorgar Permisos Especiales ('S').");
            }
        }

        if (!datosLimpios.nombre || !datosLimpios.apellidoPaterno) {
            return toast.error("El nombre y apellido no pueden contener solo espacios.");
        }

        const regexNombre = /^[a-zA-ZÀ-ÿ\s]{2,50}$/;
        const regexCorreo = /^[a-zA-Z0-9._-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,6}$/;

        if (!regexNombre.test(datosLimpios.nombre) || !regexNombre.test(datosLimpios.apellidoPaterno)) {
            return toast.error("El nombre y apellido paterno solo deben contener letras (mín. 2 caracteres).");
        }
        if (!regexCorreo.test(datosLimpios.correo)) {
            return toast.error("Por favor, introduzca un correo electrónico válido.");
        }

        setLoading(true);
        try {
            if (empleadoToEdit) {
                await actualizarEmpleado(empleadoToEdit.idEmpleado, datosLimpios);
                toast.success("Personal actualizado exitosamente.");
            } else {
                await crearEmpleado(datosLimpios);
                toast.success("Personal registrado exitosamente. Credenciales enviadas por correo.");
            }
            alGuardar();
            onClose();
        } catch (error) {
            toast.error(error.message || "Error al procesar la solicitud.");
        } finally {
            setLoading(false);
        }
    };

    // Si no es Gerente, no puede seleccionar Gerente
    const opcionesRol = esGerente ? [
        { value: 'Empleado', label: 'Empleado (Cajero)' },
        { value: 'Encargado', label: 'Encargado' },
        { value: 'Gerente', label: 'Gerente' }
    ] : [
        { value: 'Empleado', label: 'Empleado (Cajero)' },
        { value: 'Encargado', label: 'Encargado' }
    ];

    // Si no es Gerente, no puede conceder permisos S
    const opcionesPermisos = esGerente ? [
        { value: 'N', label: 'No' },
        { value: 'S', label: 'Sí' }
    ] : [
        { value: 'N', label: 'No' }
    ];

    const opcionesEstado = [
        { value: '1', label: 'Activo' },
        { value: '0', label: 'Dado de Baja' }
    ];

    return (
        <div className={styles.modalOverlay}>
            <div className={`${styles.modalContainer} ${styles.maxWidth2xl}`}>
                <div className={styles.modalHeader}>
                    <h2 className={styles.modalTitle}>{empleadoToEdit ? 'Editar Personal' : 'Registrar Nuevo Personal'}</h2>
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
                            <label>Rol de Empleado</label>
                            <SelectPremium opciones={opcionesRol} value={formData.tipo} onChange={(e) => handleChange({ target: { name: 'tipo', value: e.target.value } })} />
                        </div>
                        <div className="input-group">
                            <label>Permisos de Administrador (Nivel S)</label>
                            <SelectPremium
                                opciones={opcionesPermisos}
                                value={formData.permisos}
                                onChange={(e) => handleChange({ target: { name: 'permisos', value: e.target.value } })}
                            />
                        </div>
                    </div>

                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Correo Electrónico</label>
                            <input required type="email" name="correo" value={formData.correo} onChange={handleChange} disabled={loading} />
                        </div>

                        {empleadoToEdit && (
                            <div className="input-group">
                                <label>Estado del Empleado</label>
                                <SelectPremium opciones={opcionesEstado} value={formData.activo} onChange={(e) => handleChange({ target: { name: 'activo', value: e.target.value } })} />
                            </div>
                        )}
                    </div>

                    {(formData.tipo === 'Encargado' || formData.tipo === 'Gerente') && (
                        <div className="input-group" style={{ marginTop: '10px' }}>
                            <label>UID Tarjeta RFID (Dejar vacío para autogenerar)</label>
                            <input type="password" name="uidTarjeta" placeholder="Escanee la tarjeta RFID o deje vacío..." value={formData.uidTarjeta || ''} onChange={(e) => setFormData({ ...formData, uidTarjeta: e.target.value })} disabled={loading} />
                        </div>
                    )}

                    <div className={styles.footerActions}>
                        <button type="button" onClick={onClose} disabled={loading} className={styles.btnCancel}>Cancelar</button>
                        <button type="submit" disabled={loading} className={styles.btnSubmit}>
                            {loading ? 'Procesando...' : (empleadoToEdit ? 'Guardar Cambios' : 'Registrar Empleado')}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};
export default ModalEmpleado;