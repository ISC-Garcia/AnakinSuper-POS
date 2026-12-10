/// ARCHIVO: src/components/clientes/ListaClientes.jsx ///
import React, { useState, useEffect } from 'react';
import { Search, Plus, UserSquare, Edit, CreditCard } from 'lucide-react';
import { obtenerClientes } from '../../services/clienteService';
import ModalCliente from './ModalCliente';
import styles from '../productos/ListaProductos.module.css';

const ListaClientes = () => {
    const [clientes, setClientes] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [cargando, setCargando] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [clienteAEditar, setClienteAEditar] = useState(null);

    useEffect(() => {
        cargarDatos();
    }, []);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const data = await obtenerClientes();
            setClientes(data);
        } catch (error) {
            console.error("Error al cargar clientes", error);
        } finally {
            setCargando(false);
        }
    };

    const handleNuevoCliente = () => {
        setClienteAEditar(null);
        setIsModalOpen(true);
    };

    const handleEditar = (cliente) => {
        setClienteAEditar(cliente);
        setIsModalOpen(true);
    };

    const clientesFiltrados = clientes.filter(c =>
        (c.nombre?.toLowerCase().includes(busqueda.toLowerCase())) ||
        (c.numeroTelefono?.includes(busqueda)) ||
        (c.uidTarjeta?.includes(busqueda))
    );

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Directorio de Clientes</h1>
                    <p className={styles.textLight}>Gestión de fidelización, monedero electrónico y tarjetas RFID</p>
                </div>
                <button onClick={handleNuevoCliente} className={styles.btnAdd}>
                    <Plus size={18} /> Registrar Cliente
                </button>
            </div>

            <div className={styles.tableWrapper}>
                <div className={styles.searchContainer}>
                    <input
                        type="text"
                        placeholder="Buscar por nombre, teléfono o UID de tarjeta..."
                        className={styles.searchInput}
                        value={busqueda}
                        onChange={(e) => setBusqueda(e.target.value)}
                    />
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Cliente</th>
                                <th>Contacto</th>
                                <th>UID Tarjeta (RFID)</th>
                                <th style={{ textAlign: 'right' }}>Puntos</th>
                                <th style={{ textAlign: 'center' }}>Acciones</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="6" style={{ textAlign: 'center', padding: '30px' }}>Cargando clientes...</td></tr>
                            ) : clientesFiltrados.map((cli) => (
                                <tr key={cli.idCliente}>
                                    {/* Muestra solo el primer bloque del UUID, o '1' si es el Público General */}
                                    <td style={{ fontWeight: '700', color: 'var(--primary-color)' }} title={cli.idCliente}>
                                        {cli.idCliente === '1' ? '1' : cli.idCliente.split('-')[0]}
                                    </td>
                                    <td>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                                            <div style={{ width: '36px', height: '36px', borderRadius: '50%', backgroundColor: '#e0e7ff', color: '#4f46e5', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                                                <UserSquare size={18} />
                                            </div>
                                            <div className={styles.textDark}>
                                                {cli.nombre} {cli.apellidoPaterno} {cli.apellidoMaterno}
                                            </div>
                                        </div>
                                    </td>
                                    <td className={styles.textLight}>
                                        {cli.numeroTelefono}<br />
                                        {cli.correo}
                                    </td>
                                    <td>
                                        <div style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                            <CreditCard size={14} color="var(--text-light)" />
                                            <span style={{ fontFamily: 'monospace', color: 'var(--text-main)' }}>
                                                {cli.uidTarjeta ? "••••" + cli.uidTarjeta.slice(-4) : 'Sin asignar'}
                                            </span>
                                        </div>
                                    </td>
                                    <td className={styles.success} style={{ textAlign: 'right' }}>
                                        {cli.puntos?.toFixed(2)} pts
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <button onClick={() => handleEditar(cli)} style={{ background: 'none', border: 'none', color: 'var(--primary-color)', cursor: 'pointer' }} title="Editar">
                                            <Edit size={18} />
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>

                <ModalCliente
                    isOpen={isModalOpen}
                    onClose={() => setIsModalOpen(false)}
                    alGuardar={cargarDatos}
                    clienteToEdit={clienteAEditar}
                />
            </div>
        </div>
    );
};

export default ListaClientes;