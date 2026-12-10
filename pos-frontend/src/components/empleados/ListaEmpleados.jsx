import React, { useState, useEffect } from 'react';
import { Search, Plus, UserCircle, Shield, Edit, Trash2, KeyRound, Loader2 } from 'lucide-react';
import { obtenerEmpleados, eliminarEmpleado, restablecerContrasena } from '../../services/empleadoService';
import { useAuthStore } from '../../store/authStore';
import ModalEmpleado from './ModalEmpleado';
import ModalConfirmacion from '../ui/ModalConfirmacion';
import toast from 'react-hot-toast';
import styles from '../productos/ListaProductos.module.css';

const ListaEmpleados = () => {
    const { usuario } = useAuthStore();
    const esGerente = usuario?.tipo === 'Gerente';

    const [empleados, setEmpleados] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [cargando, setCargando] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [empleadoAEditar, setEmpleadoAEditar] = useState(null);

    const [isConfirmOpen, setIsConfirmOpen] = useState(false);
    const [idAEliminar, setIdAEliminar] = useState(null);

    const [isResetOpen, setIsResetOpen] = useState(false);
    const [empleadoAResetear, setEmpleadoAResetear] = useState(null);
    const [procesandoReset, setProcesandoReset] = useState(false);

    useEffect(() => {
        cargarDatos();
    }, []);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const data = await obtenerEmpleados();
            setEmpleados(data || []);
        } catch (error) {
            toast.error("Error al cargar el directorio de colaboradores.");
        } finally {
            setCargando(false);
        }
    };

    const handleNuevoEmpleado = () => {
        setEmpleadoAEditar(null);
        setIsModalOpen(true);
    };

    const handleEditar = (emp) => {
        if (!esGerente && emp.tipo === 'Gerente') {
            return toast.error("Acceso restringido: Solo un Gerente puede modificar expedientes de otros Gerentes.");
        }
        setEmpleadoAEditar(emp);
        setIsModalOpen(true);
    };

    const intentarEliminar = (emp) => {
        if (emp.idEmpleado === 1) {
            return toast.error("Por seguridad, el Administrador principal (ID 1) no puede ser eliminado.");
        }
        if (!esGerente && emp.tipo === 'Gerente') {
            return toast.error("Operación denegada: Un encargado no puede dar de baja a un Gerente.");
        }
        setIdAEliminar(emp.idEmpleado);
        setIsConfirmOpen(true);
    };

    const confirmarEliminacion = async () => {
        try {
            await eliminarEmpleado(idAEliminar);
            toast.success("Empleado eliminado del sistema.");
            cargarDatos();
        } catch (error) {
            toast.error(error.message || "No se puede eliminar porque tiene operaciones asociadas.");
        }
    };

    const solicitarResetClave = (emp) => {
        if (!esGerente && emp.tipo === 'Gerente') {
            return toast.error("Operación denegada: Un encargado no puede restablecer la contraseña de un Gerente.");
        }
        if (!emp.correo) {
            return toast.error("El colaborador no cuenta con correo electrónico registrado.");
        }
        setEmpleadoAResetear(emp);
        setIsResetOpen(true);
    };

    const confirmarResetClave = async () => {
        if (!empleadoAResetear) return;
        setProcesandoReset(true);
        const toastId = toast.loading("Generando nueva clave y enviando correo de acceso...");
        try {
            const res = await restablecerContrasena(empleadoAResetear.idEmpleado);
            toast.success(res.mensaje || "Clave restablecida y enviada correctamente.", { id: toastId });
            setIsResetOpen(false);
            setEmpleadoAResetear(null);
        } catch (error) {
            toast.error(error.message || "Error al restablecer la contraseña.", { id: toastId });
        } finally {
            setProcesandoReset(false);
        }
    };

    const empleadosFiltrados = empleados.filter(e =>
        (e.nombre?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (e.apellidoPaterno?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (e.idEmpleado?.toString().includes(busqueda)) ||
        (e.correo?.toLowerCase().includes(busqueda.toLowerCase()))
    );

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Gestión de Personal & Accesos</h1>
                    <p className={styles.textLight}>Administra los roles, identidades RFID y restablecimiento de contraseñas de sucursal</p>
                </div>
                <button onClick={handleNuevoEmpleado} className={styles.btnAdd}>
                    <Plus size={18} /> Registrar Empleado
                </button>
            </div>

            <div className={styles.tableWrapper}>
                <div className={styles.searchContainer}>
                    <input
                        type="text"
                        placeholder="Buscar por nombre, ID o correo..."
                        className={styles.searchInput}
                        value={busqueda}
                        onChange={(e) => setBusqueda(e.target.value)}
                    />
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>No. Emp.</th>
                                <th>Colaborador</th>
                                <th>Contacto</th>
                                <th>Rol / Puesto</th>
                                <th style={{ textAlign: 'center' }}>Permisos</th>
                                <th style={{ textAlign: 'center' }}>Estado</th>
                                <th style={{ textAlign: 'center' }}>Acciones</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="7" style={{ textAlign: 'center', padding: '30px' }}>Cargando personal...</td></tr>
                            ) : empleadosFiltrados.length === 0 ? (
                                <tr><td colSpan="7" className={styles.emptyTableMsg}>No se encontraron colaboradores registrados.</td></tr>
                            ) : empleadosFiltrados.map((emp) => (
                                <tr key={emp.idEmpleado}>
                                    <td style={{ fontWeight: '700', color: 'var(--primary-color)', fontFamily: 'monospace' }}>
                                        #{emp.idEmpleado}
                                    </td>
                                    <td>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                            <div style={{ width: '36px', height: '36px', borderRadius: '50%', backgroundColor: 'var(--accent-soft)', color: 'var(--primary-color)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 'bold' }}>
                                                {emp.nombre?.charAt(0)}{emp.apellidoPaterno?.charAt(0)}
                                            </div>
                                            <div>
                                                <div className={styles.textDark}>{emp.nombre} {emp.apellidoPaterno}</div>
                                                <div className={styles.textLight} style={{ marginTop: 0 }}>{emp.apellidoMaterno || ''}</div>
                                            </div>
                                        </div>
                                    </td>
                                    <td><span style={{ fontSize: '13px', color: 'var(--text-main)' }}>{emp.correo}</span></td>
                                    <td>
                                        <span className={styles.badge} style={{ backgroundColor: emp.tipo === 'Gerente' ? '#fef08a' : (emp.tipo === 'Encargado' ? '#e0e7ff' : '#f1f5f9'), color: emp.tipo === 'Gerente' ? '#854d0e' : (emp.tipo === 'Encargado' ? '#4338ca' : '#334155') }}>
                                            {emp.tipo === 'Gerente' ? <Shield size={12} style={{ display: 'inline', marginRight: '4px' }} /> : <UserCircle size={12} style={{ display: 'inline', marginRight: '4px' }} />}
                                            {emp.tipo}
                                        </span>
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <span style={{ fontWeight: 'bold', fontSize: '12px', color: emp.permisos === 'S' ? '#059669' : '#64748b' }}>
                                            {emp.permisos === 'S' ? 'Nivel S (Especial)' : 'Estándar (N)'}
                                        </span>
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <span style={{ display: 'inline-flex', padding: '4px 10px', borderRadius: '20px', fontSize: '12px', fontWeight: '600', backgroundColor: emp.activo === "1" ? '#d1fae5' : '#fee2e2', color: emp.activo === "1" ? '#065f46' : '#991b1b' }}>
                                            {emp.activo === "1" ? 'Activo' : 'Baja'}
                                        </span>
                                    </td>
                                    <td>
                                        <div style={{ display: 'flex', gap: '8px', justifyContent: 'center', alignItems: 'center' }}>
                                            <button
                                                onClick={() => solicitarResetClave(emp)}
                                                className={styles.actionButtonSecondary}
                                                style={{ color: '#4f46e5' }}
                                                title="Restablecer Contraseña"
                                            >
                                                <KeyRound size={18} />
                                            </button>
                                            <button onClick={() => handleEditar(emp)} className={styles.actionButton} title="Editar Expediente">
                                                <Edit size={18} />
                                            </button>
                                            <button onClick={() => intentarEliminar(emp)} className={styles.actionButtonDanger} title="Eliminar Personal">
                                                <Trash2 size={18} />
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>

                <ModalEmpleado
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    alGuardar={cargarDatos}
                    empleadoToEdit={empleadoAEditar}
                />

                <ModalConfirmacion
                    isOpen={isConfirmOpen}
                    onClose={() => setIsConfirmOpen(false)}
                    onConfirm={confirmarEliminacion}
                    mensaje="¿Estás seguro de dar de baja a este colaborador?"
                />

                {isResetOpen && empleadoAResetear && (
                    <div className={styles.modalOverlay} style={{
                        position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
                        backgroundColor: 'rgba(15, 23, 42, 0.75)',
                        display: 'flex', alignItems: 'center', justifyContent: 'center',
                        zIndex: 99999, padding: '20px'
                    }}>
                        <div style={{
                            background: '#ffffff', borderRadius: '20px', maxWidth: '460px', width: '100%',
                            padding: '30px', textAlign: 'center', boxShadow: '0 25px 50px -12px rgba(0,0,0,0.3)',
                            border: '1px solid #e2e8f0'
                        }}>
                            <div style={{
                                width: '64px', height: '64px', borderRadius: '50%', backgroundColor: '#e0e7ff',
                                color: '#4f46e5', display: 'flex', alignItems: 'center', justifyContent: 'center',
                                margin: '0 auto 16px auto'
                            }}>
                                <KeyRound size={32} />
                            </div>
                            <h2 style={{ fontSize: '20px', fontWeight: '800', color: '#0f172a', marginBottom: '8px' }}>
                                ¿Restablecer Contraseña?
                            </h2>
                            <p style={{ fontSize: '14px', color: '#475569', lineHeight: 1.5, marginBottom: '20px' }}>
                                Se generará una contraseña nueva para <strong>{empleadoAResetear.nombre} {empleadoAResetear.apellidoPaterno}</strong> y se enviará a este correo: <br />
                                <strong style={{ color: '#4f46e5' }}>{empleadoAResetear.correo}</strong>.
                            </p>
                            <div style={{ display: 'flex', gap: '12px' }}>
                                <button
                                    type="button"
                                    onClick={() => { setIsResetOpen(false); setEmpleadoAResetear(null); }}
                                    disabled={procesandoReset}
                                    style={{
                                        flex: 1, padding: '12px', borderRadius: '10px', border: '1px solid #cbd5e1',
                                        background: '#f8fafc', fontWeight: '700', cursor: 'pointer'
                                    }}
                                >
                                    Cancelar
                                </button>
                                <button
                                    type="button"
                                    onClick={confirmarResetClave}
                                    disabled={procesandoReset}
                                    style={{
                                        flex: 1.2, padding: '12px', borderRadius: '10px', border: 'none',
                                        background: '#4f46e5', color: '#ffffff', fontWeight: '800', cursor: 'pointer',
                                        display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: '8px'
                                    }}
                                >
                                    {procesandoReset ? <Loader2 size={18} className="animate-spin" /> : 'Confirmar y Enviar'}
                                </button>
                            </div>
                        </div>
                    </div>
                )}
            </div>
        </div>
    );
};

export default ListaEmpleados;