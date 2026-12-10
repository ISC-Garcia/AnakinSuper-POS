import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShoppingBag, Truck, Calendar, ArrowRight, RefreshCw, Phone, Mail, CheckCircle2 } from 'lucide-react';
import { obtenerSugerenciasReabastecimiento } from '../../services/reabastecimientoService';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';

const SugerenciasAbasto = () => {
    const navigate = useNavigate();
    const [sugerencias, setSugerencias] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [diasCobertura, setDiasCobertura] = useState(7);
    const [diasAnalisis, setDiasAnalisis] = useState(30);

    const opcionesCobertura = [
        { value: '3', label: '3 Días (Fin de semana)' },
        { value: '7', label: '7 Días (1 Semana)' },
        { value: '15', label: '15 Días (Quincena)' },
        { value: '30', label: '30 Días (Mes completo)' },
        { value: '45', label: '45 Días (Mes y medio)' },
        { value: '60', label: '60 Días (Bimestral)' }
    ];

    const opcionesAnalisis = [
        { value: '7', label: 'Últimos 7 días' },
        { value: '15', label: 'Últimos 15 días' },
        { value: '30', label: 'Últimos 30 días' },
        { value: '60', label: 'Últimos 60 días' },
        { value: '90', label: 'Últimos 90 días' }
    ];

    useEffect(() => {
        cargarDatos();
    }, [diasCobertura, diasAnalisis]);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const data = await obtenerSugerenciasReabastecimiento(diasCobertura, diasAnalisis);
            setSugerencias(data || []);
        } catch (error) {
            toast.error(error.message || "Error al calcular necesidades de reorden.");
        } finally {
            setCargando(false);
        }
    };

    const handleCrearOrdenAutomatica = (provGroup) => {
        const itemsParaModuloCompras = provGroup.productos.map(p => {
            const hoy = new Date();
            hoy.setMonth(hoy.getMonth() + 6);
            const fechaSugerida = hoy.toISOString().split('T')[0];

            return {
                idProducto: p.idProducto,
                codigoBarras: p.codigoBarras,
                nombre: p.nombreProducto,
                cantidad: p.cantidadSugerida,
                precioCompra: Number(p.costoCompra).toFixed(2),
                fechaCaducidad: fechaSugerida
            };
        });

        navigate('/compras', {
            state: {
                ordenAutomatica: {
                    idProveedor: provGroup.idProveedor,
                    nombreProveedor: provGroup.nombreProveedor,
                    diasCobertura: diasCobertura,
                    items: itemsParaModuloCompras
                }
            }
        });
    };

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1 style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                        Sugerencias de reabastecimiento
                    </h1>
                    <p className={listStyles.textLight}>
                        La cantidad sugerida depende de las ventas, los días de cobertura y las existencias.
                    </p>
                </div>
            </div>

            {/* Filtros de reabastecimiento */}
            <div className={listStyles.searchContainer} style={{ marginBottom: '24px', borderRadius: '14px', gap: '20px', display: 'flex', alignItems: 'center', flexWrap: 'wrap' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', minWidth: '280px' }}>
                    <Calendar size={18} color="var(--primary-color)" />
                    <span style={{ fontSize: '13px', fontWeight: 'bold', color: 'var(--text-main)' }}>Cobertura:</span>
                    <div style={{ flex: 1 }}>
                        <SelectPremium
                            opciones={opcionesCobertura}
                            value={String(diasCobertura)}
                            onChange={(e) => setDiasCobertura(Number(e.target.value))}
                            placeholder="Días de Cobertura"
                        />
                    </div>
                </div>

                <div style={{ display: 'flex', alignItems: 'center', gap: '10px', minWidth: '260px' }}>
                    <span style={{ fontSize: '13px', fontWeight: 'bold', color: 'var(--text-main)' }}>Analizar:</span>
                    <div style={{ flex: 1 }}>
                        <SelectPremium
                            opciones={opcionesAnalisis}
                            value={String(diasAnalisis)}
                            onChange={(e) => setDiasAnalisis(Number(e.target.value))}
                            placeholder="Historial de Ventas"
                        />
                    </div>
                </div>

                <button
                    onClick={cargarDatos}
                    className={listStyles.btnExport}
                    style={{ marginLeft: 'auto', backgroundColor: '#ffffff', color: 'var(--primary-color)', borderColor: 'var(--primary-color)' }}
                >
                    <RefreshCw size={16} /> Recalcular Sugerencias
                </button>
            </div>

            {/* CONTENIDO PRINCIPAL */}
            {cargando ? (
                <div style={{ textAlign: 'center', padding: '60px', color: 'var(--text-light)' }}>
                    <RefreshCw size={40} className="animate-spin" style={{ margin: '0 auto 16px auto', color: 'var(--primary-color)' }} />
                    <p style={{ fontSize: '16px', fontWeight: 'bold' }}>Calculando ritmo de ventas y stock de seguridad...</p>
                </div>
            ) : sugerencias.length === 0 ? (
                <div style={{ textAlign: 'center', padding: '60px', background: '#ffffff', borderRadius: '16px', border: '1px solid #e2e8f0' }}>
                    <CheckCircle2 size={54} color="#059669" style={{ margin: '0 auto 16px auto' }} />
                    <h3 style={{ fontSize: '18px', color: '#0f172a', fontWeight: '800' }}>¡Inventario en Niveles Óptimos!</h3>
                    <p style={{ color: '#64748b', maxWidth: '500px', margin: '8px auto 0 auto' }}>
                        No se detectaron faltantes de stock proyectados para los próximos {diasCobertura} días evaluando los últimos {diasAnalisis} días.
                    </p>
                </div>
            ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '28px', paddingBottom: '40px' }}>
                    {sugerencias.map((provGroup) => (
                        <div
                            key={provGroup.idProveedor}
                            style={{
                                background: '#ffffff',
                                borderRadius: '16px',
                                border: '1px solid #e2e8f0',
                                boxShadow: 'var(--shadow-sm)',
                                overflow: 'hidden'
                            }}
                        >
                            {/* CABECERA DEL PROVEEDOR */}
                            <div style={{
                                backgroundColor: '#0f172a',
                                padding: '20px 24px',
                                color: '#ffffff',
                                display: 'flex',
                                justifyContent: 'space-between',
                                alignItems: 'center',
                                flexWrap: 'wrap',
                                gap: '16px'
                            }}>
                                <div>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                                        <Truck size={22} color="#818cf8" />
                                        <h2 style={{ margin: 0, fontSize: '18px', fontWeight: '800', color: '#ffffff' }}>
                                            Para surtir con {provGroup.nombreProveedor} esta semana necesitas pedir:
                                        </h2>
                                    </div>
                                    <div style={{ display: 'flex', gap: '20px', marginTop: '6px', fontSize: '12px', color: '#94a3b8' }}>
                                        <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                            <Phone size={13} /> {provGroup.telefono}
                                        </span>
                                        <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
                                            <Mail size={13} /> {provGroup.correo}
                                        </span>
                                    </div>
                                </div>

                                <div style={{ display: 'flex', alignItems: 'center', gap: '18px' }}>
                                    <div style={{ textAlign: 'right' }}>
                                        <span style={{ display: 'block', fontSize: '11px', color: '#94a3b8', textTransform: 'uppercase', fontWeight: 'bold' }}>
                                            Inversión Estimada ({provGroup.totalPiezasSugeridas} pz)
                                        </span>
                                        <span style={{ fontSize: '20px', fontWeight: '900', color: '#34d399' }}>
                                            ${Number(provGroup.inversionTotalEstimada).toFixed(2)} MXN
                                        </span>
                                    </div>

                                    <button
                                        onClick={() => handleCrearOrdenAutomatica(provGroup)}
                                        style={{
                                            display: 'inline-flex',
                                            alignItems: 'center',
                                            gap: '8px',
                                            backgroundColor: '#4f46e5',
                                            color: '#ffffff',
                                            border: 'none',
                                            padding: '12px 20px',
                                            borderRadius: '10px',
                                            fontWeight: '800',
                                            fontSize: '14px',
                                            cursor: 'pointer',
                                            boxShadow: '0 4px 12px rgba(79, 70, 229, 0.35)',
                                            transition: 'all 0.2s'
                                        }}
                                        title="Transfiere automáticamente estos artículos y cantidades al carrito de Compras"
                                    >
                                        <ShoppingBag size={18} /> Crear Orden de Compra Automática <ArrowRight size={16} />
                                    </button>
                                </div>
                            </div>

                            {/* TABLA DE PRODUCTOS SUGERIDOS */}
                            <div style={{ overflowX: 'auto' }}>
                                <table className={listStyles.modernTable} style={{ margin: 0 }}>
                                    <thead>
                                        <tr>
                                            <th>Producto</th>
                                            <th>Código</th>
                                            <th>Departamento</th>
                                            <th style={{ textAlign: 'center' }}>Venta Promedio</th>
                                            <th style={{ textAlign: 'center' }}>Stock Actual</th>
                                            <th style={{ textAlign: 'center' }}>Sugerencia de Compra</th>
                                            <th style={{ textAlign: 'right' }}>Costo Unit.</th>
                                            <th style={{ textAlign: 'right' }}>Subtotal Estimado</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {provGroup.productos.map((item) => (
                                            <tr key={item.idProducto}>
                                                <td>
                                                    <div style={{ fontWeight: '800', color: '#0f172a', fontSize: '14px' }}>
                                                        {item.nombreProducto}
                                                    </div>
                                                    <div style={{ fontSize: '12px', color: '#059669', fontWeight: '600', marginTop: '2px' }}>
                                                        {item.explicacion}
                                                    </div>
                                                </td>
                                                <td style={{ fontFamily: 'monospace', color: '#64748b' }}>{item.codigoBarras}</td>
                                                <td><span className={listStyles.badge}>{item.categoria}</span></td>
                                                <td style={{ textAlign: 'center', fontWeight: 'bold', color: '#4f46e5' }}>
                                                    {item.ventaPromedioDiaria} pz/día
                                                </td>
                                                <td style={{ textAlign: 'center' }}>
                                                    <span style={{
                                                        display: 'inline-block',
                                                        padding: '4px 10px',
                                                        borderRadius: '12px',
                                                        fontWeight: '800',
                                                        fontSize: '12px',
                                                        backgroundColor: item.stockActual <= 3 ? '#fee2e2' : '#f1f5f9',
                                                        color: item.stockActual <= 3 ? '#991b1b' : '#334155'
                                                    }}>
                                                        {item.stockActual} pz
                                                    </span>
                                                </td>
                                                <td style={{ textAlign: 'center' }}>
                                                    <span style={{
                                                        display: 'inline-block',
                                                        padding: '6px 14px',
                                                        borderRadius: '16px',
                                                        fontWeight: '900',
                                                        fontSize: '14px',
                                                        backgroundColor: '#dcfce7',
                                                        color: '#166534',
                                                        border: '1px solid #86efac'
                                                    }}>
                                                        +{item.cantidadSugerida} pz
                                                    </span>
                                                </td>
                                                <td style={{ textAlign: 'right', color: '#475569' }}>
                                                    ${Number(item.costoCompra).toFixed(2)}
                                                </td>
                                                <td style={{ textAlign: 'right', fontWeight: 'bold', color: '#0f172a' }}>
                                                    ${Number(item.subtotalEstimado).toFixed(2)}
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
};

export default SugerenciasAbasto;