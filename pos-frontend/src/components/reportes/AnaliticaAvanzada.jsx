import React, { useState, useEffect } from 'react';
import { ComposedChart, Line, Area, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer, PieChart, Pie, Cell } from 'recharts';
import { BrainCircuit, Target, TrendingUp, ShieldAlert, Sparkles, CheckCircle, Clock, AlertTriangle } from 'lucide-react';
import { obtenerModelosAnaliticos } from '../../services/dashboardService';
import listStyles from '../productos/ListaProductos.module.css';

const COLORES_ABC = ['#10b981', '#f59e0b', '#ef4444'];

const AnaliticaAvanzada = () => {
    const [datos, setDatos] = useState(null);
    const [cargando, setCargando] = useState(true);
    const [zonaActiva, setZonaActiva] = useState('A');

    useEffect(() => {
        const cargarDatos = async () => {
            try {
                const data = await obtenerModelosAnaliticos();
                setDatos(data);
            } catch (error) {
                console.error("Error al cargar modelos analíticos:", error);
            } finally {
                setCargando(false);
            }
        };
        cargarDatos();
    }, []);

    if (cargando || !datos) {
        return (
            <div className={listStyles.inventoryLayout}>
                <h2 style={{ padding: '30px' }}>Entrenando modelos matemáticos y clasificando inventario...</h2>
            </div>
        );
    }

    const valorProyectado = datos.prediccionEstimadaSiguienteTurno != null
        ? `$${Number(datos.prediccionEstimadaSiguienteTurno).toLocaleString('es-MX', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} MXN`
        : '$0.00 MXN';

    const productosZonaA = datos.clasificacionABC?.zonaA || [];
    const productosZonaB = datos.clasificacionABC?.zonaB || [];
    const productosZonaC = datos.clasificacionABC?.zonaC || [];

    const productosActivos = zonaActiva === 'A'
        ? productosZonaA
        : (zonaActiva === 'B' ? productosZonaB : productosZonaC);

    const configZona = {
        A: {
            titulo: "Zona A (80% de los Ingresos)",
            alerta: "Artículos críticos. Prohibido agotar stock; programar compras automáticas con proveedores.",
            icono: <CheckCircle size={18} color="#047857" />,
            estiloAlerta: { backgroundColor: '#ecfdf5', borderColor: '#a7f3d0', color: '#065f46' }
        },
        B: {
            titulo: "Zona B (15% de los Ingresos)",
            alerta: "Artículos de rotación media. Monitorear existencias cada quincena para evitar sobreinventario.",
            icono: <Clock size={18} color="#b45309" />,
            estiloAlerta: { backgroundColor: '#fffbeb', borderColor: '#fde68a', color: '#92400e' }
        },
        C: {
            titulo: "Zona C (5% de los Ingresos)",
            alerta: "Artículos de baja rotación. Candidatos a liquidación, promociones, combos o descontinuación.",
            icono: <AlertTriangle size={18} color="#b91c1c" />,
            estiloAlerta: { backgroundColor: '#fef2f2', borderColor: '#fecdd3', color: '#991b1b' }
        }
    }[zonaActiva];

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1 style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        <BrainCircuit size={32} color="var(--primary-color)" /> Inteligencia de Negocio & Decisiones de Inventario
                    </h1>
                    <p className={listStyles.textLight}>Herramienta ejecutiva orientada a la rentabilidad comercial y control de existencias</p>
                </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr', gap: '24px', paddingBottom: '40px' }}>

                {/* MODELO 1: PREDICCIÓN COMERCIAL DE INGRESOS */}
                <div style={{ background: 'var(--bg-surface)', padding: '24px', borderRadius: '16px', border: '1px solid var(--border-light)' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '16px', marginBottom: '16px' }}>
                        <div>
                            <h3 style={{ fontSize: '18px', fontWeight: 'bold', margin: '0 0 6px 0', display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <TrendingUp size={20} color="#6366f1" /> Proyección Comercial de Ingresos (Tendencia Exponencial)
                            </h3>
                            <p style={{ fontSize: '13px', color: 'var(--text-light)', margin: 0 }}>
                                Estimación de ventas continuas contrastando ingresos registrados frente a la trayectoria esperada.
                            </p>
                        </div>

                        <div style={{
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: '10px',
                            background: '#e0e7ff',
                            border: '1px solid #c7d2fe',
                            padding: '8px 16px',
                            borderRadius: '10px',
                            color: '#3730a3',
                            fontSize: '13px',
                            fontWeight: '600'
                        }}>
                            <Sparkles size={18} color="#4f46e5" />
                            <span>El modelo prevé un ingreso estimado de <strong>{valorProyectado}</strong> para el próximo turno basado en la tendencia de las últimas semanas.</span>
                        </div>
                    </div>

                    <div style={{ width: '100%', height: '340px' }}>
                        <ResponsiveContainer>
                            <ComposedChart data={datos.prediccionVentas} margin={{ top: 10, right: 30, left: 0, bottom: 0 }}>
                                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                                <XAxis dataKey="fecha" fontSize={11} stroke="#94a3b8" />
                                <YAxis fontSize={12} stroke="#94a3b8" tickFormatter={(v) => `$${v}`} />
                                <Tooltip formatter={(val) => `$${Number(val).toFixed(2)}`} />
                                <Legend />
                                <Area type="monotone" dataKey="Venta Real" fill="#818cf8" stroke="#4f46e5" fillOpacity={0.25} />
                                <Line type="monotone" dataKey="Tendencia (Modelo)" stroke="#f59e0b" strokeWidth={3} strokeDasharray="5 5" />
                            </ComposedChart>
                        </ResponsiveContainer>
                    </div>
                </div>

                {/* MODELO 2: CLASIFICACIÓN ABC (PARETO) Y TABLA INTERACTIVA */}
                <div style={{ background: 'var(--bg-surface)', padding: '24px', borderRadius: '16px', border: '1px solid var(--border-light)' }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '16px', marginBottom: '16px' }}>
                        <div>
                            <h3 style={{ fontSize: '18px', fontWeight: 'bold', margin: '0 0 6px 0', display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <Target size={20} color="#10b981" /> Principio de Pareto (Clasificación Estratégica ABC)
                            </h3>
                            <p style={{ fontSize: '13px', color: 'var(--text-light)', margin: 0 }}>
                                Segmentación del catálogo ({datos.clasificacionABC.totalAnalizado} artículos analizados) para priorizar pedidos y rotación.
                            </p>
                        </div>
                    </div>

                    <div style={{ width: '100%', height: '240px', display: 'flex', alignItems: 'center', marginBottom: '20px' }}>
                        <ResponsiveContainer width="100%">
                            <PieChart>
                                <Pie data={datos.clasificacionABC.grafica} cx="50%" cy="50%" innerRadius={60} outerRadius={95} paddingAngle={4} dataKey="value">
                                    {datos.clasificacionABC.grafica.map((entry, index) => (
                                        <Cell key={`cell-${index}`} fill={COLORES_ABC[index % COLORES_ABC.length]} />
                                    ))}
                                </Pie>
                                <Tooltip formatter={(val) => `${val} Artículos`} />
                                <Legend verticalAlign="middle" align="right" layout="vertical" />
                            </PieChart>
                        </ResponsiveContainer>
                    </div>

                    {/* BOTONES DE PESTAÑAS (ZONA A, B, C) */}
                    <div style={{ display: 'flex', gap: '8px', borderBottom: '2px solid #e2e8f0', paddingBottom: '10px', marginBottom: '16px' }}>
                        <button
                            onClick={() => setZonaActiva('A')}
                            style={{
                                padding: '8px 18px',
                                borderRadius: '8px',
                                border: 'none',
                                fontWeight: '700',
                                fontSize: '13px',
                                cursor: 'pointer',
                                transition: 'all 0.2s',
                                backgroundColor: zonaActiva === 'A' ? '#10b981' : '#f1f5f9',
                                color: zonaActiva === 'A' ? '#ffffff' : '#475569'
                            }}
                        >
                            ⭐ Zona A ({productosZonaA.length} productos) - 80% Ingresos
                        </button>
                        <button
                            onClick={() => setZonaActiva('B')}
                            style={{
                                padding: '8px 18px',
                                borderRadius: '8px',
                                border: 'none',
                                fontWeight: '700',
                                fontSize: '13px',
                                cursor: 'pointer',
                                transition: 'all 0.2s',
                                backgroundColor: zonaActiva === 'B' ? '#f59e0b' : '#f1f5f9',
                                color: zonaActiva === 'B' ? '#ffffff' : '#475569'
                            }}
                        >
                            Zona B ({productosZonaB.length} productos) - 15% Ingresos
                        </button>
                        <button
                            onClick={() => setZonaActiva('C')}
                            style={{
                                padding: '8px 18px',
                                borderRadius: '8px',
                                border: 'none',
                                fontWeight: '700',
                                fontSize: '13px',
                                cursor: 'pointer',
                                transition: 'all 0.2s',
                                backgroundColor: zonaActiva === 'C' ? '#ef4444' : '#f1f5f9',
                                color: zonaActiva === 'C' ? '#ffffff' : '#475569'
                            }}
                        >
                            Zona C ({productosZonaC.length} productos) - 5% Rotación Baja
                        </button>
                    </div>

                    {/* ALERTA OPERATIVA DINÁMICA DE LA PESTAÑA SELECCIONADA */}
                    <div style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: '12px',
                        border: '1px solid',
                        padding: '12px 18px',
                        borderRadius: '8px',
                        fontSize: '13px',
                        fontWeight: '600',
                        marginBottom: '16px',
                        ...configZona.estiloAlerta
                    }}>
                        {configZona.icono}
                        <span>{configZona.alerta}</span>
                    </div>

                    {/* TABLA DETALLADA DE PRODUCTOS POR ZONA */}
                    <div style={{ overflowX: 'auto', border: '1px solid #e2e8f0', borderRadius: '8px' }}>
                        <table className={listStyles.modernTable} style={{ margin: 0 }}>
                            <thead>
                                <tr>
                                    <th>Producto</th>
                                    <th>Categoría</th>
                                    <th style={{ textAlign: 'right' }}>Ingresos Generados</th>
                                    <th style={{ textAlign: 'right' }}>% Aportado al Negocio</th>
                                    <th style={{ textAlign: 'left' }}>Acción Sugerida</th>
                                </tr>
                            </thead>
                            <tbody>
                                {productosActivos.length === 0 ? (
                                    <tr>
                                        <td colSpan="5" style={{ textAlign: 'center', padding: '24px', color: '#64748b' }}>
                                            No hay artículos clasificados en esta zona para el periodo evaluado.
                                        </td>
                                    </tr>
                                ) : (
                                    productosActivos.map((p, idx) => (
                                        <tr key={`${p.producto}-${idx}`}>
                                            <td><strong>{p.producto}</strong></td>
                                            <td><span className={listStyles.badge}>{p.categoria}</span></td>
                                            <td style={{ textAlign: 'right', fontWeight: 'bold' }}>${Number(p.ingresos).toFixed(2)}</td>
                                            <td style={{ textAlign: 'right', fontWeight: '800', color: zonaActiva === 'A' ? '#059669' : (zonaActiva === 'B' ? '#d97706' : '#dc2626') }}>
                                                {Number(p.porcentajeAportado).toFixed(2)}%
                                            </td>
                                            <td style={{ fontSize: '12px', color: '#334155' }}>{p.accionSugerida}</td>
                                        </tr>
                                    ))
                                )}
                            </tbody>
                        </table>
                    </div>
                </div>

            </div>
        </div>
    );
};

export default AnaliticaAvanzada;