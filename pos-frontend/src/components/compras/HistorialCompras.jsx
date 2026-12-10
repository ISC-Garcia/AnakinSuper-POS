import React, { useState, useEffect } from 'react';
import { PackagePlus, Eye, CalendarSearch, Download } from 'lucide-react';
import axios from 'axios';
import { obtenerCompras } from '../../services/compraService';
import { obtenerEmpleados } from '../../services/empleadoService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import ModalDetalleCompra from './ModalDetalleCompra';
import toast from 'react-hot-toast';
import styles from '../productos/ListaProductos.module.css';

const HistorialCompras = () => {
    const hoy = obtenerFechaLocal();

    const [compras, setCompras] = useState([]);
    const [empleados, setEmpleados] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [cargando, setCargando] = useState(true);

    const [compraSeleccionada, setCompraSeleccionada] = useState(null);
    const [isModalOpen, setIsModalOpen] = useState(false);

    useEffect(() => {
        cargarDatos();
    }, []);

    const handleExportarExcel = async () => {
        try {
            const response = await axios.get('/compras/exportar/excel', { responseType: 'blob' });
            const url = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', 'Historial_Compras.xlsx');
            document.body.appendChild(link);
            link.click();
            link.parentNode.removeChild(link);
            toast.success("Reporte exportado correctamente.");
        } catch (error) {
            toast.error("Error al exportar el archivo Excel.");
        }
    };

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const dataCompras = await obtenerCompras();
            const dataOrdenada = (dataCompras || []).sort((a, b) => b.idCompra - a.idCompra);
            setCompras(dataOrdenada);

            try {
                const dataEmpleados = await obtenerEmpleados();
                setEmpleados(dataEmpleados || []);
            } catch {
                setEmpleados([]);
            }
        } catch (error) {
            console.error("Error al cargar historial de compras", error);
            toast.error("Error al cargar historial de compras.");
        } finally {
            setCargando(false);
        }
    };

    const formatearProveedor = (prov) => {
        if (!prov) return 'Sin proveedor asignado';
        const idCorto = prov.idProveedor ? (prov.idProveedor.includes('-') ? prov.idProveedor.split('-')[0] : prov.idProveedor) : 'S/I';
        const nombreCompleto = `${prov.nombre || ''} ${prov.apellidoPaterno || ''} ${prov.apellidoMaterno || ''}`.trim();
        return `[${idCorto}] ${nombreCompleto}`;
    };

    const formatearEmpleado = (emp) => {
        if (!emp) return 'ID: Desconocido';
        const id = emp.idEmpleado;
        const infoEmpleado = empleados.find(e => e.idEmpleado === id) || emp;
        const nombreCompleto = `${infoEmpleado.nombre || ''} ${infoEmpleado.apellidoPaterno || ''} ${infoEmpleado.apellidoMaterno || ''}`.trim();
        return `[ID: ${id}] ${nombreCompleto || 'Sin nombre registrado'}`;
    };

    const comprasFiltradas = compras.filter(c => {
        const provNombre = c.proveedor ? `${c.proveedor.nombre} ${c.proveedor.apellidoPaterno} ${c.proveedor.apellidoMaterno || ''}`.toLowerCase() : '';
        const idProv = c.proveedor?.idProveedor ? c.proveedor.idProveedor.toLowerCase() : '';
        const textoBusqueda = busqueda.toLowerCase();

        const coincideTexto = c.idCompra?.toString().includes(textoBusqueda) ||
            provNombre.includes(textoBusqueda) ||
            idProv.includes(textoBusqueda);

        let coincideFecha = true;
        if (fechaInicio || fechaFin) {
            const fechaCompraObj = new Date(`${c.fechaImpresion}T00:00:00`);
            if (fechaInicio && fechaFin) {
                const inicioObj = new Date(`${fechaInicio}T00:00:00`);
                const finObj = new Date(`${fechaFin}T23:59:59`);
                coincideFecha = fechaCompraObj >= inicioObj && fechaCompraObj <= finObj;
            } else if (fechaInicio) {
                const inicioObj = new Date(`${fechaInicio}T00:00:00`);
                coincideFecha = fechaCompraObj >= inicioObj;
            } else if (fechaFin) {
                const finObj = new Date(`${fechaFin}T23:59:59`);
                coincideFecha = fechaCompraObj <= finObj;
            }
        }
        return coincideTexto && coincideFecha;
    });

    const abrirDetalles = (compra) => {
        setCompraSeleccionada(compra);
        setIsModalOpen(true);
    };

    const limpiarFiltros = () => {
        setBusqueda('');
        setFechaInicio(hoy);
        setFechaFin(hoy);
    };

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Historial de Abastecimiento</h1>
                    <p className={styles.textLight}>Registro de compras a proveedores e ingresos al inventario</p>
                </div>
            </div>

            <div className={styles.tableWrapper}>
                <div className={`${styles.searchContainer} ${styles.filterContainer}`}>
                    <div className={styles.searchFlex}>
                        <input
                            type="text"
                            placeholder="Buscar por folio, UUID o nombre de proveedor..."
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

                    <button onClick={handleExportarExcel} className={styles.btnExport}>
                        <Download size={16} /> Exportar Excel
                    </button>
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>Folio Compra</th>
                                <th>Fecha Registro</th>
                                <th>Proveedor</th>
                                <th>Recibió (Empleado)</th>
                                <th style={{ textAlign: 'right' }}>Total Invertido</th>
                                <th style={{ textAlign: 'center' }}>Detalles</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>Cargando historial...</td></tr>
                            ) : comprasFiltradas.length === 0 ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>No se encontraron registros para los filtros seleccionados.</td></tr>
                            ) : comprasFiltradas.map((compra) => (
                                <tr key={compra.idCompra}>
                                    <td style={{ fontWeight: '700', color: 'var(--primary-color)' }}>#{compra.idCompra}</td>
                                    <td>{compra.fechaImpresion} {compra.horaImpresion}</td>
                                    <td>
                                        <div className={styles.textDark}>{formatearProveedor(compra.proveedor)}</div>
                                    </td>
                                    <td>
                                        <div className={styles.textDark}>{formatearEmpleado(compra.empleado)}</div>
                                    </td>
                                    <td className={styles.danger} style={{ textAlign: 'right' }}>
                                        ${compra.totalCompra?.toFixed(2)}
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <button onClick={() => abrirDetalles(compra)} className={styles.actionButtonSecondary} title="Ver detalles">
                                            <Eye size={20} />
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>

            <ModalDetalleCompra isOpen={isModalOpen} onClose={() => setIsModalOpen(false)} compra={compraSeleccionada} />
        </div>
    );
};

export default HistorialCompras;