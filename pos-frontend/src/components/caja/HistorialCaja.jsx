import React, { useState, useEffect } from 'react';
import { Banknote, CalendarSearch, Printer, Search, RotateCcw, ArrowDownRight, LogOut, Download } from 'lucide-react';
import { obtenerHistorialCaja, descargarTicketCajaPdf } from '../../services/cajaService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import toast from 'react-hot-toast';
import styles from '../productos/ListaProductos.module.css';

const HistorialCaja = () => {
    const hoy = obtenerFechaLocal();

    const [operaciones, setOperaciones] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [cargando, setCargando] = useState(true);
    const [imprimiendoId, setImprimiendoId] = useState(null);

    useEffect(() => {
        cargarHistorial();
    }, [fechaInicio, fechaFin]);

    const cargarHistorial = async () => {
        setCargando(true);
        try {
            const data = await obtenerHistorialCaja(fechaInicio, fechaFin, busqueda);
            setOperaciones(data || []);
        } catch (error) {
            toast.error("Error al cargar historial de operaciones de caja.");
        } finally {
            setCargando(false);
        }
    };

    const handleBuscar = (e) => {
        e.preventDefault();
        cargarHistorial();
    };

    const handleLimpiar = () => {
        setBusqueda('');
        setFechaInicio(hoy);
        setFechaFin(hoy);
    };

    const handleReimprimir = async (idOperacion) => {
        setImprimiendoId(idOperacion);
        toast.loading("Obteniendo comprobante de caja...", { id: "printCajaToast" });
        try {
            const blob = await descargarTicketCajaPdf(idOperacion);
            const pdfUrl = URL.createObjectURL(blob);
            const printWindow = window.open(pdfUrl, '_blank');
            if (printWindow) {
                printWindow.onload = () => { printWindow.print(); };
                toast.success("Abriendo visor de impresión térmica.", { id: "printCajaToast" });
            } else {
                const link = document.createElement('a');
                link.href = pdfUrl;
                link.download = `corte_caja_${idOperacion}.pdf`;
                link.click();
                toast.success("Descargando comprobante en PDF.", { id: "printCajaToast" });
            }
        } catch (error) {
            toast.error("No se pudo obtener el PDF de la operación.", { id: "printCajaToast" });
        } finally {
            setImprimiendoId(null);
        }
    };

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Auditoría y Movimientos de Caja</h1>
                    <p className={styles.textLight}>Consulta, supervisión y reimpresión de retiros de efectivo y cortes de turno</p>
                </div>
            </div>

            <div className={styles.tableWrapper}>
                <div className={`${styles.searchContainer} ${styles.filterContainer}`}>
                    <form onSubmit={handleBuscar} className={styles.searchFlex} style={{ display: 'flex', gap: '8px' }}>
                        <div className={styles.searchForm} style={{ width: '100%' }}>
                            <Search size={18} color="var(--text-light)" />
                            <input
                                type="text"
                                placeholder="Buscar por folio, tipo o nombre de cajero..."
                                className={styles.searchFormInput}
                                value={busqueda}
                                onChange={(e) => setBusqueda(e.target.value)}
                            />
                        </div>
                    </form>

                    <div className={styles.dateFilterGroup}>
                        <CalendarSearch size={18} color="var(--text-light)" />
                        <span className={styles.dateLabel}>Desde:</span>
                        <input
                            type="date"
                            className={styles.dateInput}
                            value={fechaInicio}
                            onChange={(e) => setFechaInicio(e.target.value)}
                        />
                        <span className={styles.dateLabel}>Hasta:</span>
                        <input
                            type="date"
                            className={styles.dateInput}
                            value={fechaFin}
                            onChange={(e) => setFechaFin(e.target.value)}
                        />
                    </div>

                    <button onClick={handleLimpiar} className={styles.btnClearFilters}>
                        <RotateCcw size={14} style={{ display: 'inline', marginRight: '4px' }} /> Hoy / Limpiar
                    </button>
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>Folio Operación</th>
                                <th>Fecha y Hora</th>
                                <th>Tipo de Operación</th>
                                <th>Colaborador / Cajero</th>
                                <th style={{ textAlign: 'right' }}>Monto Retirado</th>
                                <th style={{ textAlign: 'center' }}>Reimprimir</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>Consultando movimientos...</td></tr>
                            ) : operaciones.length === 0 ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>No se encontraron movimientos de caja en este periodo.</td></tr>
                            ) : operaciones.map((op) => {
                                const emp = op.empleado;
                                const nombreCompleto = emp
                                    ? `[ID: ${emp.idEmpleado}] ${emp.nombre} ${emp.apellidoPaterno} ${emp.apellidoMaterno || ''}`.trim()
                                    : 'Sin empleado asignado';

                                const esCierre = op.nombreOperacion?.toLowerCase().includes('cierre') || op.nombreOperacion?.toLowerCase().includes('corte');

                                return (
                                    <tr key={op.idOperacionCaja}>
                                        <td style={{ fontWeight: '700', color: 'var(--primary-color)', fontFamily: 'monospace' }}>
                                            #{op.idOperacionCaja}
                                        </td>
                                        <td>{op.fecha} {op.hora}</td>
                                        <td>
                                            <span
                                                className={styles.badge}
                                                style={{
                                                    backgroundColor: esCierre ? '#fee2e2' : '#dcfce7',
                                                    color: esCierre ? '#991b1b' : '#166534',
                                                    borderColor: esCierre ? '#fca5a5' : '#86efac',
                                                    display: 'inline-flex',
                                                    alignItems: 'center',
                                                    gap: '6px'
                                                }}
                                            >
                                                {esCierre ? <LogOut size={12} /> : <ArrowDownRight size={12} />}
                                                {op.nombreOperacion}
                                            </span>
                                        </td>
                                        <td>
                                            <div className={styles.textDark}>{nombreCompleto}</div>
                                        </td>
                                        <td className={styles.danger} style={{ textAlign: 'right', fontSize: '15px' }}>
                                            -${Number(op.cantidad).toFixed(2)}
                                        </td>
                                        <td style={{ textAlign: 'center' }}>
                                            <button
                                                onClick={() => handleReimprimir(op.idOperacionCaja)}
                                                disabled={imprimiendoId === op.idOperacionCaja}
                                                className={styles.actionButtonSecondary}
                                                title="Reimprimir Comprobante Térmico"
                                            >
                                                <Printer size={18} />
                                            </button>
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
};

export default HistorialCaja;