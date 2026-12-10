import React, { useState, useEffect } from 'react';
import { Search, Plus, Truck, Edit, Trash2 } from 'lucide-react';
import { obtenerProveedores, eliminarProveedor } from '../../services/proveedorService';
import ModalProveedor from './ModalProveedor';
import ModalConfirmacion from '../ui/ModalConfirmacion';
import toast from 'react-hot-toast';
import styles from '../productos/ListaProductos.module.css';

const ListaProveedores = () => {
    const [proveedores, setProveedores] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [cargando, setCargando] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [proveedorAEditar, setProveedorAEditar] = useState(null);

    const [isConfirmOpen, setIsConfirmOpen] = useState(false);
    const [idAEliminar, setIdAEliminar] = useState(null);

    useEffect(() => {
        cargarDatos();
    }, []);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const data = await obtenerProveedores();
            setProveedores(data);
        } catch (error) {
            console.error("Error al cargar proveedores", error);
        } finally {
            setCargando(false);
        }
    };

    const handleNuevoProveedor = () => {
        setProveedorAEditar(null);
        setIsModalOpen(true);
    };

    const handleEditar = (prov) => {
        setProveedorAEditar(prov);
        setIsModalOpen(true);
    };

    const intentarEliminar = (id) => {
        setIdAEliminar(id);
        setIsConfirmOpen(true);
    };

    const confirmarEliminacion = async () => {
        try {
            await eliminarProveedor(idAEliminar);
            toast.success("Proveedor eliminado correctamente.");
            cargarDatos();
        } catch (error) {
            toast.error("No se puede eliminar este proveedor porque tiene compras asociadas.");
        }
    };

    const proveedoresFiltrados = proveedores.filter(p =>
        (p.nombre?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (p.apellidoPaterno?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (p.correo?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (p.idProveedor?.toLowerCase().includes(busqueda.toLowerCase()))
    );

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Directorio de Proveedores</h1>
                    <p className={styles.textLight}>Gestión de socios comerciales, compras y abastecimiento de sucursal</p>
                </div>
                <button onClick={handleNuevoProveedor} className={styles.btnAdd}>
                    <Plus size={18} /> Registrar Proveedor
                </button>
            </div>

            <div className={styles.tableWrapper}>
                <div className={styles.searchContainer}>
                    <input
                        type="text"
                        placeholder="Buscar por nombre, correo o ID de proveedor..."
                        className={styles.searchInput}
                        value={busqueda}
                        onChange={(e) => setBusqueda(e.target.value)}
                    />
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>ID Comercial</th>
                                <th>Proveedor / Razón Social</th>
                                <th>Teléfono</th>
                                <th>Correo Electrónico</th>
                                <th style={{ textAlign: 'center' }}>Acciones</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="5" style={{ textAlign: 'center', padding: '30px' }}>Cargando directorio de proveedores...</td></tr>
                            ) : proveedoresFiltrados.length === 0 ? (
                                <tr><td colSpan="5" className={styles.emptyTableMsg}>No se encontraron proveedores registrados.</td></tr>
                            ) : proveedoresFiltrados.map((prov) => {
                                const idCorto = prov.idProveedor
                                    ? (prov.idProveedor.includes('-') ? prov.idProveedor.split('-')[0] : prov.idProveedor.substring(0, 8))
                                    : 'S/I';

                                return (
                                    <tr key={prov.idProveedor}>
                                        <td
                                            style={{ fontWeight: '700', color: 'var(--primary-color)', fontFamily: 'monospace', cursor: 'pointer' }}
                                            title={prov.idProveedor}
                                        >
                                            {idCorto}
                                        </td>
                                        <td>
                                            <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                                <div style={{ width: '36px', height: '36px', borderRadius: '50%', backgroundColor: '#fef3c7', color: '#b45309', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                    <Truck size={18} />
                                                </div>
                                                <div className={styles.textDark}>
                                                    {prov.nombre} {prov.apellidoPaterno} {prov.apellidoMaterno || ''}
                                                </div>
                                            </div>
                                        </td>
                                        <td style={{ fontWeight: '500' }}>{prov.numeroTelefono}</td>
                                        <td className={styles.textLight}>{prov.correo}</td>
                                        <td>
                                            <div style={{ display: 'flex', gap: '12px', justifyContent: 'center' }}>
                                                <button onClick={() => handleEditar(prov)} className={styles.actionButton} title="Editar datos">
                                                    <Edit size={18} />
                                                </button>
                                                <button onClick={() => intentarEliminar(prov.idProveedor)} className={styles.actionButtonDanger} title="Eliminar proveedor">
                                                    <Trash2 size={18} />
                                                </button>
                                            </div>
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                </div>

                <ModalProveedor
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    alGuardar={cargarDatos}
                    proveedorToEdit={proveedorAEditar}
                />

                <ModalConfirmacion
                    isOpen={isConfirmOpen}
                    onClose={() => setIsConfirmOpen(false)}
                    onConfirm={confirmarEliminacion}
                    mensaje="¿Estás seguro de eliminar este proveedor de forma permanente? No podrá revertir esta acción."
                />
            </div>
        </div>
    );
};

export default ListaProveedores;