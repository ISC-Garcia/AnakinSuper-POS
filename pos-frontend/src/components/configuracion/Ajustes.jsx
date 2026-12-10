import React, { useState, useEffect } from 'react';
import { Settings, Printer, Save, CheckCircle2, ShieldCheck, Database } from 'lucide-react';
import { obtenerConfiguracionSucursal, actualizarConfiguracionSucursal } from '../../services/sucursalService';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';
import styles from './Ajustes.module.css';

const Ajustes = () => {
    const [impresoraLocal, setImpresoraLocal] = useState('POS-58');
    const [impresoraServidor, setImpresoraServidor] = useState('POS-58');
    const [sucursalData, setSucursalData] = useState(null);
    const [guardarEnServidor, setGuardarEnServidor] = useState(true);
    const [cargando, setCargando] = useState(true);

    useEffect(() => {
        cargarConfiguracionHibrida();
    }, []);

    const cargarConfiguracionHibrida = async () => {
        setCargando(true);
        try {
            const conf = await obtenerConfiguracionSucursal();
            if (conf) {
                setSucursalData(conf);
                setImpresoraServidor(conf.impresoraPredeterminada || 'POS-58');
            }

            const impLocal = localStorage.getItem('anakins-printer');
            if (impLocal) {
                setImpresoraLocal(impLocal);
            } else if (conf?.impresoraPredeterminada) {
                setImpresoraLocal(conf.impresoraPredeterminada);
                localStorage.setItem('anakins-printer', conf.impresoraPredeterminada);
            }
        } catch (error) {
            const impLocal = localStorage.getItem('anakins-printer');
            if (impLocal) setImpresoraLocal(impLocal);
        } finally {
            setCargando(false);
        }
    };

    const handleGuardar = async (e) => {
        e.preventDefault();
        const nombreLimpio = impresoraLocal.trim();
        if (!nombreLimpio) return toast.error("El nombre de la impresora no puede estar vacío.");

        localStorage.setItem('anakins-printer', nombreLimpio);

        if (guardarEnServidor && sucursalData) {
            try {
                await actualizarConfiguracionSucursal({
                    ...sucursalData,
                    impresoraPredeterminada: nombreLimpio
                });
                setImpresoraServidor(nombreLimpio);
                toast.success("Configuración guardada en terminal local y respaldada en servidor.");
                return;
            } catch (error) {
                toast.error("Se guardó en la terminal local, pero falló el respaldo en servidor.");
                return;
            }
        }

        toast.success("Configuración de terminal local guardada.");
    };

    return (
        <div className={listStyles.inventoryLayout}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1>Ajustes del Sistema & Hardware</h1>
                    <p className={listStyles.textLight}>Impresoras de tickets y periféricos</p>
                </div>
            </div>

            <div className={styles.card}>
                <div className={styles.formWrapper}>
                    <div className={styles.header}>
                        <Settings size={28} />
                        <h2 className={styles.title}>Impresoras de tickets</h2>
                    </div>

                    <form onSubmit={handleGuardar} className={styles.form}>
                        <div className={styles.inputGroup}>
                            <label className={styles.inputLabel}>
                                <Printer size={16} /> Nombre de la Impresora Térmica para esta Terminal:
                            </label>
                            <input
                                type="text"
                                className="checkout-input"
                                value={impresoraLocal}
                                onChange={(e) => setImpresoraLocal(e.target.value)}
                                placeholder="Ej. POS-58"
                                required
                            />
                            <span className={styles.hint}>
                                Debe coincidir con el nombre de Windows en "Dispositivos e Impresoras". Se guarda en <strong>localStorage</strong> de esta PC.
                            </span>
                        </div>

                        <div style={{
                            backgroundColor: '#f8fafc',
                            border: '1px solid #e2e8f0',
                            borderRadius: '10px',
                            padding: '14px',
                            fontSize: '12px',
                            color: '#475569',
                            display: 'flex',
                            flexDirection: 'column',
                            gap: '8px'
                        }}>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', color: '#0f172a', fontWeight: 'bold' }}>
                                <Database size={15} color="#4f46e5" />
                                <span>Impresora de respaldo en base de datos: <strong>{impresoraServidor}</strong></span>
                            </div>
                            <label style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: 'pointer', marginTop: '4px' }}>
                                <input
                                    type="checkbox"
                                    checked={guardarEnServidor}
                                    onChange={(e) => setGuardarEnServidor(e.target.checked)}
                                    style={{ width: '16px', height: '16px' }}
                                />
                                <span style={{ fontWeight: '600' }}>Actualizar también la impresora por defecto de la sucursal en el servidor</span>
                            </label>
                        </div>

                        <button type="submit" className={styles.btnSave} disabled={cargando}>
                            <Save size={18} /> Guardar Configuración
                        </button>
                    </form>
                </div>
            </div>
        </div>
    );
};

export default Ajustes;