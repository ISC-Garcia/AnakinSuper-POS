import React, { useState, useEffect } from 'react';
import { ReceiptText, Eye, CalendarSearch, Download } from 'lucide-react';
import { obtenerTickets } from '../../services/ticketService';
import { obtenerEmpleados } from '../../services/empleadoService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import { useAuthStore } from '../../store/authStore';
import toast from 'react-hot-toast';
import ModalDetalleTicket from './ModalDetalleTicket';
import styles from '../productos/ListaProductos.module.css';
import axios from 'axios';

const HistorialTickets = () => {
    const hoy = obtenerFechaLocal();
    const { usuario } = useAuthStore();
    const puedeExportar = usuario?.tipo === 'Gerente' || (usuario?.tipo === 'Encargado' && (usuario?.permisos === 'S' || usuario?.permisos === 's'));

    const [tickets, setTickets] = useState([]);
    const [empleados, setEmpleados] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [cargando, setCargando] = useState(true);
    const [ticketSeleccionado, setTicketSeleccionado] = useState(null);
    const [isModalOpen, setIsModalOpen] = useState(false);

    useEffect(() => {
        cargarDatos();
    }, [fechaInicio, fechaFin]);

    const handleExportarExcel = async () => {
        if (!puedeExportar) {
            return toast.error("No cuenta con permisos para exportar reportes de venta.");
        }
        try {
            const storage = JSON.parse(localStorage.getItem('anakins-auth-storage'));
            const token = storage?.state?.token;

            let url = '/tickets/exportar/excel?';
            if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
            if (fechaFin) url += `fechaFin=${fechaFin}`;

            const response = await axios.get(url, {
                responseType: 'blob',
                headers: { Authorization: `Bearer ${token}` }
            });

            const fileUrl = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = fileUrl;
            link.setAttribute('download', 'Historial_Ventas.xlsx');
            document.body.appendChild(link);
            link.click();
            link.parentNode.removeChild(link);

            toast.success("Reporte Excel generado correctamente.");
        } catch (error) {
            toast.error("Error al generar el reporte Excel.");
        }
    };

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const dataTickets = await obtenerTickets(fechaInicio, fechaFin);
            const dataOrdenada = (dataTickets || []).sort((a, b) => b.idTicket - a.idTicket);
            setTickets(dataOrdenada);

            try {
                const dataEmpleados = await obtenerEmpleados();
                setEmpleados(dataEmpleados || []);
            } catch {
                setEmpleados([]);
            }
        } catch (error) {
            console.error("Error al cargar auditoría", error);
            toast.error("Error al cargar tickets.");
        } finally {
            setCargando(false);
        }
    };

    const ticketsFiltrados = tickets.filter(t => {
        return t.idTicket?.toString().includes(busqueda) || t.tipoPago?.toLowerCase().includes(busqueda.toLowerCase());
    });

    const abrirDetalles = (ticket) => {
        setTicketSeleccionado(ticket);
        setIsModalOpen(true);
    };

    const limpiarFiltros = () => {
        setBusqueda('');
        setFechaInicio(hoy);
        setFechaFin(hoy);
    };

    const getNombreEmpleado = (idEmpleado) => {
        const emp = empleados.find(e => e.idEmpleado === idEmpleado);
        if (emp) {
            return `${emp.idEmpleado} - ${emp.nombre} ${emp.apellidoPaterno} ${emp.apellidoMaterno || ''}`.trim();
        }
        return `Cajero #${idEmpleado}`;
    };

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Auditoría y Operaciones</h1>
                    <p className={styles.textLight}>Consulta, filtra y reimprime tickets de venta históricos</p>
                </div>
            </div>

            <div className={styles.tableWrapper}>
                <div className={`${styles.searchContainer} ${styles.filterContainer}`}>
                    <div className={styles.searchFlex}>
                        <input
                            type="text"
                            placeholder="Buscar por folio o método de pago..."
                            className={styles.searchInput}
                            value={busqueda}
                            onChange={(e) => setBusqueda(e.target.value)}
                        />
                    </div>

                    <div className={styles.dateFilterGroup}>
                        <CalendarSearch size={18} color="var(--text-light)" />
                        <span className={styles.dateLabel}>Desde:</span>
                        <input type="date" className={styles.dateInput} value={fechaInicio} onChange={(e) => setFechaInicio(e.target.value)} />
                        <span className={styles.dateLabel}>Hasta:</span>
                        <input type="date" className={styles.dateInput} value={fechaFin} onChange={(e) => setFechaFin(e.target.value)} />
                    </div>

                    <button onClick={limpiarFiltros} className={styles.btnClearFilters}>
                        Hoy / Limpiar
                    </button>

                    {puedeExportar && (
                        <button onClick={handleExportarExcel} className={styles.btnExport}>
                            <Download size={16} /> Exportar Excel
                        </button>
                    )}
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>Folio</th>
                                <th>Fecha y Hora</th>
                                <th>Cajero</th>
                                <th>Tipo de Pago</th>
                                <th style={{ textAlign: 'right' }}>Total</th>
                                <th style={{ textAlign: 'center' }}>Acción</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>Cargando auditoría...</td></tr>
                            ) : ticketsFiltrados.length === 0 ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>No se encontraron tickets con esos filtros.</td></tr>
                            ) : ticketsFiltrados.map((ticket) => (
                                <tr key={ticket.idTicket}>
                                    <td style={{ fontWeight: '700', color: 'var(--primary-color)' }}>#{ticket.idTicket}</td>
                                    <td>{ticket.fechaImpresion} {ticket.horaImpresion}</td>
                                    <td>{getNombreEmpleado(ticket.idEmpleado)}</td>
                                    <td><span className={styles.badge}>{ticket.tipoPago}</span></td>
                                    <td className={styles.success} style={{ textAlign: 'right' }}>
                                        ${ticket.totalVenta?.toFixed(2)}
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <button onClick={() => abrirDetalles(ticket)} className={styles.actionButtonSecondary} title="Ver e Imprimir">
                                            <Eye size={20} />
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>

            <ModalDetalleTicket isOpen={isModalOpen} onClose={() => setIsModalOpen(false)} ticket={ticketSeleccionado} />
        </div>
    );
};

export default HistorialTickets;