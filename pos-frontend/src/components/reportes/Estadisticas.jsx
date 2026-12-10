import React, { useState, useEffect } from 'react';
import {
    BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid,
    PieChart, Pie, Cell, Legend, AreaChart, Area
} from 'recharts';
import {
    AlertOctagon, TrendingUp, ReceiptText, Download,
    CalendarSearch, Percent, ShoppingBag, Clock, Users, Flame, RotateCcw,
    Layers, Award, SunMedium, Building2
} from 'lucide-react';
import axios from 'axios';
import { obtenerDatosDashboard } from '../../services/dashboardService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';
import styles from './Estadisticas.module.css';

const COLORES_PIE = ['#10b981', '#3b82f6', '#f59e0b', '#8b5cf6'];
const COLOR_BARRA_TOP = '#4f46e5';
const COLOR_BARRA_HUESOS = '#f43f5e';
const COLOR_BARRA_EMPLEADOS = '#10b981';

const SUCURSALES_OPCIONES = [
    { value: 'ALL', label: 'Todas las Sucursales (Consolidado Global)' },
    { value: '1', label: "Sucursal #1 - Anakin's Super Matriz (Veracruz)" }
];

const Estadisticas = () => {
    const hoy = obtenerFechaLocal();

    const [dashboardData, setDashboardData] = useState(null);
    const [cargando, setCargando] = useState(true);

    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [sucursalSeleccionada, setSucursalSeleccionada] = useState('ALL');

    useEffect(() => {
        cargarDatos();
    }, [fechaInicio, fechaFin, sucursalSeleccionada]);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const data = await obtenerDatosDashboard(fechaInicio, fechaFin);
            setDashboardData(data);
        } catch (e) {
            console.error("Error al cargar dashboard:", e);
            toast.error("Error al consultar métricas ejecutivas.");
        } finally {
            setCargando(false);
        }
    };

    const handleExportarExcel = async () => {
        try {
            const storage = JSON.parse(localStorage.getItem('anakins-auth-storage'));
            const token = storage?.state?.token;

            let url = '/dashboard/exportar/excel?';
            if (fechaInicio) url += `fechaInicio=${fechaInicio}&`;
            if (fechaFin) url += `fechaFin=${fechaFin}&`;
            url += `sucursal=${sucursalSeleccionada}`;

            const response = await axios.get(url, {
                responseType: 'blob',
                headers: { Authorization: `Bearer ${token}` }
            });
            const fileUrl = window.URL.createObjectURL(new Blob([response.data]));
            const link = document.createElement('a');
            link.href = fileUrl;
            link.setAttribute('download', `Dashboard_Metricas_${sucursalSeleccionada}.xlsx`);
            document.body.appendChild(link);
            link.click();
            link.parentNode.removeChild(link);
            window.URL.revokeObjectURL(fileUrl);
            toast.success("Métricas exportadas correctamente.");
        } catch (error) {
            toast.error("Error al exportar el archivo Excel.");
        }
    };

    const limpiarFiltros = () => {
        setFechaInicio(hoy);
        setFechaFin(hoy);
        setSucursalSeleccionada('ALL');
    };

    if (cargando && !dashboardData) {
        return (
            <div className={listStyles.inventoryLayout}>
                <h2 style={{ padding: '30px' }}>Calculando indicadores en tiempo real...</h2>
            </div>
        );
    }

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1>Dashboard Ejecutivo & Business Intelligence</h1>
                    <p className={listStyles.textLight}>Métricas de rentabilidad bruta, rotación de mercancía y productividad horaria</p>
                </div>
            </div>

            <div className={listStyles.searchContainer} style={{ marginBottom: '20px', borderRadius: '12px', gap: '16px' }}>
                <div style={{ width: '320px' }}>
                    <SelectPremium
                        opciones={SUCURSALES_OPCIONES}
                        value={sucursalSeleccionada}
                        onChange={(e) => setSucursalSeleccionada(e.target.value)}
                        placeholder="Filtrar Sucursal"
                    />
                </div>

                <div className={listStyles.dateFilterGroup}>
                    <CalendarSearch size={18} color="var(--text-light)" />
                    <span className={listStyles.dateLabel}>Desde:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaInicio} onChange={(e) => setFechaInicio(e.target.value)} />
                    <span className={listStyles.dateLabel}>Hasta:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaFin} onChange={(e) => setFechaFin(e.target.value)} />
                </div>

                <button onClick={limpiarFiltros} className={listStyles.btnClearFilters}>
                    <RotateCcw size={14} style={{ display: 'inline', marginRight: '4px' }} /> Hoy / Limpiar
                </button>

                <button onClick={handleExportarExcel} className={listStyles.btnExport} style={{ marginLeft: 'auto' }}>
                    <Download size={18} /> Exportar Métricas (Excel)
                </button>
            </div>

            {dashboardData && (
                <div className={listStyles.tableContainer} style={{ paddingRight: '12px', background: 'transparent' }}>

                    {/* FILA 1: KPIS FINANCIEROS Y VOLUMEN */}
                    <div className={styles.dashboardGrid}>
                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper} ${styles.iconPrimary}`}>
                                <TrendingUp size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>INGRESOS NETOS</p>
                                <h2 className={styles.statValue}>${dashboardData.ingresosTotalesHoy?.toFixed(2)}</h2>
                            </div>
                        </div>

                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper} ${styles.iconSuccess}`}>
                                <Percent size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>MARGEN BRUTO</p>
                                <h2 className={styles.statValue}>{dashboardData.margenUtilidadBrutaGlobal?.toFixed(2)}%</h2>
                            </div>
                        </div>

                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper} ${styles.iconPurple}`}>
                                <ReceiptText size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>TICKET PROMEDIO</p>
                                <h2 className={styles.statValue}>${dashboardData.ticketPromedio?.toFixed(2)}</h2>
                            </div>
                        </div>

                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper} ${styles.iconSuccess}`}>
                                <ShoppingBag size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>PIEZAS VENDIDAS</p>
                                <h2 className={styles.statValue}>{dashboardData.productosTotalesVendidos} pz</h2>
                            </div>
                        </div>
                    </div>

                    {/* FILA 2: NUEVOS KPIS DE CANJE, TAMAÑO DE CESTA Y AFLUENCIA */}
                    <div className={styles.dashboardGrid} style={{ marginTop: '-4px' }}>
                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper}`} style={{ backgroundColor: '#e0f2fe', color: '#0284c7' }}>
                                <Layers size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>ARTÍCULOS / TICKET</p>
                                <h2 className={styles.statValue}>{dashboardData.promedioArticulosPorTicket} pz</h2>
                            </div>
                        </div>

                        <div className={styles.statCard}>
                            <div className={`${styles.iconBoxWrapper}`} style={{ backgroundColor: '#fef3c7', color: '#d97706' }}>
                                <Award size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>PUNTOS CANJEADOS</p>
                                <h2 className={styles.statValue}>${dashboardData.totalPuntosCanjeados?.toFixed(2)} pts</h2>
                            </div>
                        </div>

                        <div className={styles.statCard} style={{ gridColumn: 'span 2' }}>
                            <div className={`${styles.iconBoxWrapper}`} style={{ backgroundColor: '#ffedd5', color: '#ea580c' }}>
                                <SunMedium size={26} />
                            </div>
                            <div className={styles.statInfo}>
                                <p className={styles.statLabel}>HORARIO PICO DE AFLUENCIA</p>
                                <h2 className={styles.statValue} style={{ fontSize: '20px' }}>{dashboardData.horarioPico}</h2>
                            </div>
                        </div>
                    </div>

                    {/* FILA 3: TOP 5 VENTAS Y FRANJA HORARIA */}
                    <div className={styles.chartsGrid}>
                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <Flame size={18} color="#4f46e5" /> Top 5 Productos Más Vendidos
                            </h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <BarChart data={dashboardData.topProductos || []} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                                        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e2e8f0" />
                                        <XAxis dataKey="name" stroke="#94a3b8" fontSize={11} tickFormatter={(tick) => tick.length > 12 ? tick.substring(0, 12) + '...' : tick} />
                                        <YAxis stroke="#94a3b8" fontSize={12} />
                                        <Tooltip cursor={{ fill: '#f8fafc' }} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Bar dataKey="Unidades" fill={COLOR_BARRA_TOP} radius={[6, 6, 0, 0]} barSize={38} />
                                    </BarChart>
                                </ResponsiveContainer>
                            </div>
                        </div>

                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <Clock size={18} color="#06b6d4" /> Ventas por Franja Horaria
                            </h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <AreaChart data={dashboardData.ventasPorHora || []} margin={{ top: 10, right: 10, left: -10, bottom: 0 }}>
                                        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e2e8f0" />
                                        <XAxis dataKey="hora" stroke="#94a3b8" fontSize={11} />
                                        <YAxis stroke="#94a3b8" fontSize={12} tickFormatter={(v) => `$${v}`} />
                                        <Tooltip formatter={(v) => `$${Number(v).toFixed(2)}`} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Area type="monotone" dataKey="Total" stroke="#06b6d4" fill="#cffafe" fillOpacity={0.6} strokeWidth={2} />
                                    </AreaChart>
                                </ResponsiveContainer>
                            </div>
                        </div>
                    </div>

                    {/* FILA 4: PRODUCTIVIDAD Y TOP 5 MENOR ROTACIÓN ("HUESOS") */}
                    <div className={styles.chartsGrid} style={{ marginTop: '24px' }}>
                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <Users size={18} color="#10b981" /> Productividad por Colaborador (Ventas Brutas)
                            </h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <BarChart data={dashboardData.topEmpleados || []} margin={{ top: 10, right: 10, left: -10, bottom: 0 }}>
                                        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e2e8f0" />
                                        <XAxis dataKey="name" stroke="#94a3b8" fontSize={11} />
                                        <YAxis stroke="#94a3b8" fontSize={12} tickFormatter={(v) => `$${v}`} />
                                        <Tooltip formatter={(v) => `$${Number(v).toFixed(2)}`} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Bar dataKey="Ventas" fill={COLOR_BARRA_EMPLEADOS} radius={[6, 6, 0, 0]} barSize={38} />
                                    </BarChart>
                                </ResponsiveContainer>
                            </div>
                        </div>

                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <AlertOctagon size={18} color="#f43f5e" /> Top 5 Productos con Menor Rotación ("Huesos")
                            </h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <BarChart data={dashboardData.productosMenorRotacion || []} margin={{ top: 10, right: 10, left: -20, bottom: 0 }}>
                                        <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#e2e8f0" />
                                        <XAxis dataKey="name" stroke="#94a3b8" fontSize={11} tickFormatter={(tick) => tick.length > 12 ? tick.substring(0, 12) + '...' : tick} />
                                        <YAxis stroke="#94a3b8" fontSize={12} />
                                        <Tooltip cursor={{ fill: '#fef2f2' }} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Bar dataKey="Unidades" fill={COLOR_BARRA_HUESOS} radius={[6, 6, 0, 0]} barSize={38} />
                                    </BarChart>
                                </ResponsiveContainer>
                            </div>
                        </div>
                    </div>

                    {/* FILA 5: CATEGORÍAS Y DISTRIBUCIÓN POR MÉTODO DE PAGO */}
                    <div className={styles.chartsGrid} style={{ marginTop: '24px', paddingBottom: '40px' }}>
                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle}>Ventas por Categoría / Departamento</h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <PieChart>
                                        <Pie data={dashboardData.ventasPorCategoria || []} dataKey="Total" nameKey="name" cx="50%" cy="50%" innerRadius={55} outerRadius={95} paddingAngle={4}>
                                            {(dashboardData.ventasPorCategoria || []).map((entry, index) => (
                                                <Cell key={`cat-${index}`} fill={COLORES_PIE[index % COLORES_PIE.length]} />
                                            ))}
                                        </Pie>
                                        <Tooltip formatter={(v) => `$${Number(v).toFixed(2)}`} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Legend verticalAlign="bottom" height={36} />
                                    </PieChart>
                                </ResponsiveContainer>
                            </div>
                        </div>

                        <div className={styles.chartCard}>
                            <h3 className={styles.chartTitle}>Distribución por Medio de Pago</h3>
                            <div className={styles.chartWrapper}>
                                <ResponsiveContainer>
                                    <PieChart>
                                        <Pie data={dashboardData.ingresosPorPago || []} dataKey="Total" nameKey="name" cx="50%" cy="50%" innerRadius={55} outerRadius={95} paddingAngle={4}>
                                            {(dashboardData.ingresosPorPago || []).map((entry, index) => (
                                                <Cell key={`pay-${index}`} fill={COLORES_PIE[index % COLORES_PIE.length]} />
                                            ))}
                                        </Pie>
                                        <Tooltip formatter={(v) => `$${Number(v).toFixed(2)}`} contentStyle={{ borderRadius: '8px', border: 'none', boxShadow: 'var(--shadow-md)' }} />
                                        <Legend verticalAlign="bottom" height={36} />
                                    </PieChart>
                                </ResponsiveContainer>
                            </div>
                        </div>
                    </div>

                </div>
            )}
        </div>
    );
};

export default Estadisticas;