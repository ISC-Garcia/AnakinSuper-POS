import React, { useState, useEffect } from 'react';
import {
    DollarSign, CalendarSearch, Download, FileSpreadsheet, FileText,
    TrendingUp, Percent, PackageCheck, RotateCcw
} from 'lucide-react';
import {
    obtenerReporteGanancias,
    descargarReporteGananciasExcel,
    descargarReporteGananciasPdf
} from '../../services/dashboardService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';
import statStyles from './Estadisticas.module.css';

const ReporteGanancias = () => {
    const hoy = obtenerFechaLocal();

    const [items, setItems] = useState([]);
    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [cargando, setCargando] = useState(true);
    const [busqueda, setBusqueda] = useState('');

    useEffect(() => {
        cargarReporte();
    }, [fechaInicio, fechaFin]);

    const cargarReporte = async () => {
        setCargando(true);
        try {
            const data = await obtenerReporteGanancias(fechaInicio, fechaFin);
            setItems(data || []);
        } catch (error) {
            toast.error("Error al cargar el reporte de rentabilidad.");
        } finally {
            setCargando(false);
        }
    };

    const handleExportarExcel = async () => {
        toast.loading("Generando Excel de rentabilidad...", { id: "excelGanancias" });
        try {
            const blob = await descargarReporteGananciasExcel(fechaInicio, fechaFin);
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = `Reporte_Rentabilidad_${fechaInicio}_al_${fechaFin}.xlsx`;
            document.body.appendChild(a);
            a.click();
            a.parentNode.removeChild(a);
            window.URL.revokeObjectURL(url);
            toast.success("Excel descargado exitosamente.", { id: "excelGanancias" });
        } catch (e) {
            toast.error("Error al exportar el archivo Excel.", { id: "excelGanancias" });
        }
    };

    const handleExportarPdf = async () => {
        toast.loading("Generando PDF corporativo...", { id: "pdfGanancias" });
        try {
            const blob = await descargarReporteGananciasPdf(fechaInicio, fechaFin);
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = `Reporte_Rentabilidad_${fechaInicio}_al_${fechaFin}.pdf`;
            document.body.appendChild(a);
            a.click();
            a.parentNode.removeChild(a);
            window.URL.revokeObjectURL(url);
            toast.success("PDF generado exitosamente.", { id: "pdfGanancias" });
        } catch (e) {
            toast.error("Error al exportar el documento PDF.", { id: "pdfGanancias" });
        }
    };

    const itemsFiltrados = items.filter(it =>
        it.producto?.toLowerCase().includes(busqueda.toLowerCase()) ||
        it.codigoBarras?.includes(busqueda) ||
        it.categoria?.toLowerCase().includes(busqueda.toLowerCase()) ||
        String(it.idTicket).includes(busqueda)
    );

    const totalVenta = itemsFiltrados.reduce((acc, cur) => acc + Number(cur.totalVentaLinea || 0), 0);
    const totalCosto = itemsFiltrados.reduce((acc, cur) => acc + Number(cur.costoTotalLinea || 0), 0);
    const totalUtilidad = itemsFiltrados.reduce((acc, cur) => acc + Number(cur.utilidadBruta || 0), 0);
    const margenGlobal = totalVenta > 0 ? (totalUtilidad / totalVenta) * 100 : 0;

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1>Reporte de Rentabilidad y Utilidades Brutas</h1>
                    <p className={listStyles.textLight}>Análisis financiero detallado partida por partida contrastando costo de compra y venta</p>
                </div>
            </div>

            <div className={listStyles.searchContainer} style={{ marginBottom: '16px', borderRadius: '12px' }}>
                <input
                    type="text"
                    placeholder="Buscar por ticket, producto, código o dpto..."
                    className={listStyles.searchInput}
                    style={{ maxWidth: '320px' }}
                    value={busqueda}
                    onChange={(e) => setBusqueda(e.target.value)}
                />

                <div className={listStyles.dateFilterGroup}>
                    <CalendarSearch size={18} color="var(--text-light)" />
                    <span className={listStyles.dateLabel}>Desde:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaInicio} onChange={(e) => setFechaInicio(e.target.value)} />
                    <span className={listStyles.dateLabel}>Hasta:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaFin} onChange={(e) => setFechaFin(e.target.value)} />
                </div>

                <button onClick={() => { setBusqueda(''); setFechaInicio(hoy); setFechaFin(hoy); }} className={listStyles.btnClearFilters}>
                    <RotateCcw size={14} style={{ display: 'inline', marginRight: '4px' }} /> Hoy / Limpiar
                </button>

                <div style={{ display: 'flex', gap: '8px', marginLeft: 'auto' }}>
                    <button onClick={handleExportarExcel} className={listStyles.btnExport}>
                        <FileSpreadsheet size={16} /> Exportar Excel
                    </button>
                    <button onClick={handleExportarPdf} className={listStyles.btnExport} style={{ borderColor: 'var(--primary-color)', color: 'var(--primary-color)' }}>
                        <FileText size={16} /> Exportar PDF
                    </button>
                </div>
            </div>

            <div className={statStyles.dashboardGrid} style={{ marginBottom: '16px' }}>
                <div className={statStyles.statCard}>
                    <div className={`${statStyles.iconBoxWrapper} ${statStyles.iconPrimary}`}>
                        <DollarSign size={24} />
                    </div>
                    <div className={statStyles.statInfo}>
                        <p className={statStyles.statLabel}>VENTA NETA TOTAL</p>
                        <h2 className={statStyles.statValue}>${totalVenta.toFixed(2)}</h2>
                    </div>
                </div>

                <div className={statStyles.statCard}>
                    <div className={`${statStyles.iconBoxWrapper} ${statStyles.iconDanger}`}>
                        <PackageCheck size={24} />
                    </div>
                    <div className={statStyles.statInfo}>
                        <p className={statStyles.statLabel}>COSTO MERCANCÍA VENDIDA</p>
                        <h2 className={`${statStyles.statValue} ${statStyles.statValueDanger}`}>${totalCosto.toFixed(2)}</h2>
                    </div>
                </div>

                <div className={statStyles.statCard}>
                    <div className={`${statStyles.iconBoxWrapper} ${statStyles.iconSuccess}`}>
                        <TrendingUp size={24} />
                    </div>
                    <div className={statStyles.statInfo}>
                        <p className={statStyles.statLabel}>UTILIDAD BRUTA GENERADA</p>
                        <h2 className={statStyles.statValue} style={{ color: 'var(--success)' }}>+${totalUtilidad.toFixed(2)}</h2>
                    </div>
                </div>

                <div className={statStyles.statCard}>
                    <div className={`${statStyles.iconBoxWrapper} ${statStyles.iconPurple}`}>
                        <Percent size={24} />
                    </div>
                    <div className={statStyles.statInfo}>
                        <p className={statStyles.statLabel}>MARGEN BRUTO PROMEDIO</p>
                        <h2 className={statStyles.statValue}>{margenGlobal.toFixed(2)}%</h2>
                    </div>
                </div>
            </div>

            <div className={listStyles.tableWrapper}>
                <div className={listStyles.tableContainer}>
                    <table className={listStyles.modernTable}>
                        <thead>
                            <tr>
                                <th>Fecha</th>
                                <th>Folio Ticket</th>
                                <th>Código</th>
                                <th>Producto</th>
                                <th>Departamento</th>
                                <th style={{ textAlign: 'center' }}>Cant.</th>
                                <th style={{ textAlign: 'right' }}>Costo U.</th>
                                <th style={{ textAlign: 'right' }}>P. Venta</th>
                                <th style={{ textAlign: 'right' }}>Venta Neta</th>
                                <th style={{ textAlign: 'right' }}>Utilidad Bruta</th>
                                <th style={{ textAlign: 'right' }}>Margen (%)</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="11" className={listStyles.emptyTableMsg}>Analizando costos y utilidades...</td></tr>
                            ) : itemsFiltrados.length === 0 ? (
                                <tr><td colSpan="11" className={listStyles.emptyTableMsg}>No se encontraron movimientos para el filtro seleccionado.</td></tr>
                            ) : itemsFiltrados.map((it, idx) => (
                                <tr key={`${it.idTicket}-${it.codigoBarras}-${idx}`}>
                                    <td>{it.fecha}</td>
                                    <td style={{ fontWeight: '700', color: 'var(--primary-color)' }}>#{it.idTicket}</td>
                                    <td style={{ fontFamily: 'monospace', color: 'var(--text-secondary)' }}>{it.codigoBarras}</td>
                                    <td><strong>{it.producto}</strong></td>
                                    <td><span className={listStyles.badge}>{it.categoria}</span></td>
                                    <td style={{ textAlign: 'center' }}>{it.cantidad}</td>
                                    <td style={{ textAlign: 'right', color: '#64748b' }}>${Number(it.costoCompra).toFixed(2)}</td>
                                    <td style={{ textAlign: 'right' }}>${Number(it.precioVenta).toFixed(2)}</td>
                                    <td style={{ textAlign: 'right', fontWeight: 'bold' }}>${Number(it.totalVentaLinea).toFixed(2)}</td>
                                    <td style={{ textAlign: 'right', fontWeight: '800', color: Number(it.utilidadBruta) >= 0 ? 'var(--success)' : 'var(--danger)' }}>
                                        ${Number(it.utilidadBruta).toFixed(2)}
                                    </td>
                                    <td style={{ textAlign: 'right', fontWeight: '800', color: Number(it.margenBrutoPorcentaje) >= 0 ? 'var(--success)' : 'var(--danger)' }}>
                                        {Number(it.margenBrutoPorcentaje).toFixed(2)}%
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
};

export default ReporteGanancias;