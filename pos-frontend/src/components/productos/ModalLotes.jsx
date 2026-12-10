import React, { useState, useEffect } from 'react';
import { X, CalendarClock, AlertOctagon, Loader2 } from 'lucide-react';
import axios from 'axios';
import { obtenerLotesPorProducto } from '../../services/productoService';
import toast from 'react-hot-toast';
import styles from '../ui/ModalForm.module.css';

const MOTIVOS_ESTANDAR = [
    "Caducidad",
    "Daño / Merma Física",
    "Robo / Extravío",
    "Consumo Interno"
];

const ModalLotes = ({ isOpen, onClose, producto, alAjustar }) => {
    const [lotes, setLotes] = useState([]);
    const [cargando, setCargando] = useState(true);
    const [procesando, setProcesando] = useState(false);
    const [mermaActiva, setMermaActiva] = useState(null);
    const [cantidadMerma, setCantidadMerma] = useState('');
    const [motivoMerma, setMotivoMerma] = useState('');

    useEffect(() => {
        if (isOpen && producto) {
            cargarLotes();
            setMermaActiva(null);
            setCantidadMerma('');
            setMotivoMerma('');
        }
    }, [isOpen, producto]);

    const cargarLotes = async () => {
        setCargando(true);
        try {
            const data = await obtenerLotesPorProducto(producto.idProducto);
            setLotes(data || []);
        } catch (error) {
            toast.error("Error al cargar lotes.");
        } finally {
            setCargando(false);
        }
    };

    const handleProcesarMerma = async (e, idLote, maxStock) => {
        e.preventDefault();
        const cant = parseInt(cantidadMerma, 10);
        if (isNaN(cant) || cant <= 0 || cant > maxStock) {
            return toast.error(`Cantidad de baja inválida. Debe ser entre 1 y ${maxStock} piezas.`);
        }
        if (!motivoMerma || motivoMerma.trim().length < 3) {
            return toast.error("El motivo de la merma/baja es obligatorio y debe ser descriptivo.");
        }

        setProcesando(true);
        try {
            await axios.post(`/productos/lotes/${idLote}/ajuste`, {
                cantidadReducir: cant,
                motivo: motivoMerma.trim()
            });

            toast.success(`Ajuste de inventario persistido: -${cant} pz en Lote #${idLote}.`);
            setMermaActiva(null);
            setCantidadMerma('');
            setMotivoMerma('');
            cargarLotes();
            if (alAjustar) alAjustar();
        } catch (error) {
            toast.error(error.response?.data || "Error al procesar el ajuste de inventario.");
        } finally {
            setProcesando(false);
        }
    };

    if (!isOpen || !producto) return null;

    return (
        <div className={styles.modalOverlay}>
            <div className={`${styles.modalContainer} ${styles.maxWidth2xl}`}>
                <div className={styles.modalHeader} style={{ backgroundColor: '#1e293b' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '10px', color: 'white' }}>
                        <CalendarClock size={24} color="#818cf8" />
                        <div>
                            <h2 className={styles.modalTitle} style={{ color: 'white' }}>Control de Lotes y Mermas</h2>
                            <p style={{ margin: 0, fontSize: '13px', color: '#94a3b8' }}>{producto.nombre}</p>
                        </div>
                    </div>
                    <button onClick={onClose} className={styles.btnClose}><X size={24} /></button>
                </div>

                <div className={styles.modalBody} style={{ padding: '24px' }}>
                    <div style={{ background: '#fffbeb', border: '1px solid #fde68a', padding: '14px', borderRadius: '8px', marginBottom: '16px', display: 'flex', gap: '12px', alignItems: 'flex-start' }}>
                        <AlertOctagon size={20} color="#d97706" style={{ flexShrink: 0, marginTop: '2px' }} />
                        <p style={{ margin: 0, fontSize: '13px', color: '#92400e', lineHeight: 1.5 }}>
                            <strong>Registro Inmutable de Bajas:</strong> Las mermas registradas por caducidad, daño físico, robo o consumo interno se descontarán del stock físico y quedarán asentadas con fecha, hora, IP y usuario en la bitácora de auditoría.
                        </p>
                    </div>

                    <table style={{ width: '100%', borderCollapse: 'collapse', border: '1px solid #e2e8f0', borderRadius: '8px', overflow: 'hidden' }}>
                        <thead style={{ background: '#f8fafc', borderBottom: '2px solid #cbd5e1' }}>
                            <tr>
                                <th style={{ padding: '14px', textAlign: 'left', fontSize: '12px', color: '#475569' }}>Lote ID</th>
                                <th style={{ padding: '14px', textAlign: 'center', fontSize: '12px', color: '#475569' }}>Vencimiento</th>
                                <th style={{ padding: '14px', textAlign: 'center', fontSize: '12px', color: '#475569' }}>Stock Real</th>
                                <th style={{ padding: '14px', textAlign: 'center', fontSize: '12px', color: '#475569' }}>Acción</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="4" style={{ textAlign: 'center', padding: '30px' }}>Consultando almacén...</td></tr>
                            ) : lotes.length === 0 ? (
                                <tr><td colSpan="4" style={{ textAlign: 'center', padding: '30px', color: '#e11d48', fontWeight: 'bold' }}>No hay lotes con existencias disponibles.</td></tr>
                            ) : (
                                lotes.map((lote) => {
                                    const isVencido = new Date(lote.fechaCaducidad) <= new Date();
                                    return (
                                        <React.Fragment key={lote.idLote}>
                                            <tr style={{ borderBottom: '1px solid #f1f5f9' }}>
                                                <td style={{ padding: '14px', fontWeight: 'bold', fontSize: '14px', color: '#0f172a' }}>
                                                    #{lote.idLote}
                                                </td>
                                                <td style={{ padding: '14px', textAlign: 'center' }}>
                                                    <span style={{
                                                        backgroundColor: isVencido ? '#fef2f2' : '#ecfdf5',
                                                        color: isVencido ? '#dc2626' : '#059669',
                                                        padding: '6px 12px', borderRadius: '12px', fontSize: '12px', fontWeight: 'bold', border: `1px solid ${isVencido ? '#fecdd3' : '#a7f3d0'}`
                                                    }}>
                                                        {lote.fechaCaducidad} {isVencido && ' (Caducado)'}
                                                    </span>
                                                </td>
                                                <td style={{ padding: '14px', textAlign: 'center', fontWeight: '900', fontSize: '16px', color: '#4f46e5' }}>
                                                    {lote.cantidadActual} pz
                                                </td>
                                                <td style={{ padding: '14px', textAlign: 'center' }}>
                                                    <button
                                                        onClick={() => {
                                                            setMermaActiva(mermaActiva === lote.idLote ? null : lote.idLote);
                                                            setMotivoMerma('');
                                                            setCantidadMerma('');
                                                        }}
                                                        style={{ background: '#f1f5f9', color: '#e11d48', border: '1px solid #cbd5e1', padding: '8px 12px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold', fontSize: '12px', display: 'inline-flex', alignItems: 'center', gap: '6px' }}
                                                    >
                                                        <AlertOctagon size={14} /> Registrar Baja
                                                    </button>
                                                </td>
                                            </tr>
                                            {mermaActiva === lote.idLote && (
                                                <tr style={{ backgroundColor: '#f8fafc' }}>
                                                    <td colSpan="4" style={{ padding: '16px 24px', borderBottom: '2px solid #cbd5e1' }}>
                                                        <form onSubmit={(e) => handleProcesarMerma(e, lote.idLote, lote.cantidadActual)} style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>

                                                            <div>
                                                                <label style={{ fontSize: '12px', fontWeight: 'bold', color: '#475569', marginBottom: '6px', display: 'block' }}>
                                                                    Categoría del Motivo:
                                                                </label>
                                                                <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginBottom: '8px' }}>
                                                                    {MOTIVOS_ESTANDAR.map(mot => (
                                                                        <button
                                                                            key={mot}
                                                                            type="button"
                                                                            onClick={() => setMotivoMerma(mot)}
                                                                            style={{
                                                                                padding: '5px 12px',
                                                                                borderRadius: '16px',
                                                                                fontSize: '11px',
                                                                                fontWeight: '700',
                                                                                cursor: 'pointer',
                                                                                border: '1px solid #cbd5e1',
                                                                                backgroundColor: motivoMerma === mot ? '#4f46e5' : '#ffffff',
                                                                                color: motivoMerma === mot ? '#ffffff' : '#334155'
                                                                            }}
                                                                        >
                                                                            {mot}
                                                                        </button>
                                                                    ))}
                                                                </div>
                                                                <textarea
                                                                    rows="2"
                                                                    value={motivoMerma}
                                                                    onChange={(e) => setMotivoMerma(e.target.value)}
                                                                    style={{ padding: '10px', border: '1px solid #cbd5e1', borderRadius: '6px', outline: 'none', fontSize: '13px', resize: 'none', width: '100%' }}
                                                                    placeholder="Especifique el motivo detallado de la baja para auditoría..."
                                                                    required
                                                                />
                                                            </div>

                                                            <div style={{ display: 'flex', justifyContent: 'flex-end', alignItems: 'center', gap: '14px' }}>
                                                                <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                                                    <label style={{ fontSize: '12px', fontWeight: 'bold', color: '#475569' }}>Piezas a Descontar:</label>
                                                                    <input
                                                                        type="number"
                                                                        min="1"
                                                                        max={lote.cantidadActual}
                                                                        value={cantidadMerma}
                                                                        onChange={(e) => setCantidadMerma(e.target.value)}
                                                                        style={{ padding: '8px', width: '90px', border: '2px solid #e11d48', borderRadius: '6px', outline: 'none', fontSize: '14px', textAlign: 'center', fontWeight: 'bold' }}
                                                                        placeholder={`Máx ${lote.cantidadActual}`}
                                                                        required
                                                                    />
                                                                </div>

                                                                <button
                                                                    type="submit"
                                                                    disabled={procesando}
                                                                    style={{ background: '#e11d48', color: 'white', border: 'none', padding: '10px 22px', borderRadius: '6px', cursor: 'pointer', fontWeight: 'bold', fontSize: '13px', display: 'inline-flex', alignItems: 'center', gap: '6px' }}
                                                                >
                                                                    {procesando ? <Loader2 size={16} className="animate-spin" /> : 'Confirmar Baja'}
                                                                </button>
                                                            </div>
                                                        </form>
                                                    </td>
                                                </tr>
                                            )}
                                        </React.Fragment>
                                    );
                                })
                            )}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );
};

export default ModalLotes;