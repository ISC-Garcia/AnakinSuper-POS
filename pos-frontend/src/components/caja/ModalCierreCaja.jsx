import React, { useState, useEffect } from 'react';
import { Lock, AlertTriangle, Calendar } from 'lucide-react';
import { obtenerSaldoDiario, registrarOperacionCaja } from '../../services/cajaService';
import { useAuthStore } from '../../store/authStore';
import toast from 'react-hot-toast';
import qz from 'qz-tray';
import styles from './ModalCaja.module.css';

const ModalCierreCaja = ({ isOpen, onClose, datosPendiente = null, onCierreExitoso = null }) => {
    const { usuario, logout } = useAuthStore();
    const [saldo, setSaldo] = useState(0);
    const [cargando, setCargando] = useState(true);

    useEffect(() => {
        if (isOpen && usuario) {
            if (datosPendiente && datosPendiente.montoPendiente != null) {
                setSaldo(Number(datosPendiente.montoPendiente));
                setCargando(false);
            } else {
                consultarSaldo();
            }
        }
    }, [isOpen, usuario, datosPendiente]);

    const consultarSaldo = async () => {
        setCargando(true);
        try {
            const saldoActual = await obtenerSaldoDiario(usuario.idEmpleado);
            setSaldo(saldoActual);
        } catch (error) {
            toast.error("Error al consultar caja");
        } finally {
            setCargando(false);
        }
    };

    const handleConfirmarCierre = async () => {
        try {
            const fechaACerrar = datosPendiente?.fechaPendiente || null;
            const nombreOp = datosPendiente ? 'Cierre Caja Extemporáneo' : 'Cierre Caja';
            const data = await registrarOperacionCaja(usuario.idEmpleado, saldo, nombreOp, fechaACerrar);

            if (data.pdfBase64) {
                try {
                    if (window.qz && qz.websocket) {
                        if (!qz.websocket.isActive()) {
                            await qz.websocket.connect();
                        }
                        const printerName = localStorage.getItem('anakins-printer') || 'POS-58';
                        const config = qz.configs.create(printerName);

                        await qz.print(config, [{ type: 'pdf', format: 'base64', data: data.pdfBase64 }]);
                    }
                } catch (qzErr) {
                    console.warn("Impresión térmica omitida o QZ Tray no conectado:", qzErr);
                }
            }

            if (datosPendiente) {
                toast.success("Corte pendiente regularizado exitosamente. Caja habilitada para hoy.");
                if (onCierreExitoso) onCierreExitoso();
                onClose();
            } else {
                toast.success("Cierre de Caja impreso y registrado. Cerrando sesión...");
                setTimeout(() => {
                    logout();
                }, 2000);
            }

        } catch (error) {
            toast.error(error.message || "Error al realizar corte.");
        }
    };

    if (!isOpen) return null;

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modalContainer}>
                <div className={styles.modalHeaderBlue} style={{ backgroundColor: datosPendiente ? '#991b1b' : '#1e3a8a' }}>
                    <Lock size={48} className={styles.headerIcon} />
                    <h2 className={styles.modalTitle}>
                        {datosPendiente ? 'Regularización de Corte' : 'Corte de Caja'}
                    </h2>
                    <p className={styles.modalSubtitle}>
                        {datosPendiente ? `Jornada del ${datosPendiente.fechaPendiente}` : 'Cierre de operaciones de turno'}
                    </p>
                </div>

                <div className={styles.modalBody}>
                    {datosPendiente && (
                        <div style={{
                            width: '100%',
                            backgroundColor: '#fef2f2',
                            border: '1px solid #fecdd3',
                            borderRadius: '8px',
                            padding: '12px',
                            fontSize: '13px',
                            color: '#991b1b',
                            display: 'flex',
                            alignItems: 'center',
                            gap: '8px'
                        }}>
                            <Calendar size={18} />
                            <span>Cerrando jornada omitida de la fecha: <strong>{datosPendiente.fechaPendiente}</strong></span>
                        </div>
                    )}

                    {cargando ? (
                        <p className={styles.loadingText}>Calculando flujo de efectivo...</p>
                    ) : (
                        <div className={styles.saldoContainer}>
                            <h3 className={styles.saldoLabel}>
                                {datosPendiente ? 'Efectivo por Entregar de esa Fecha' : 'Saldo Actual en Caja'}
                            </h3>
                            <p className={styles.saldoAmount}>${Number(saldo).toFixed(2)}</p>
                        </div>
                    )}

                    {!datosPendiente && saldo >= 5000 && (
                        <div className={styles.alertBox}>
                            <AlertTriangle size={20} className={styles.alertIcon} />
                            <p><strong>Alerta:</strong> El efectivo en caja supera los $5,000. Se recomienda realizar un retiro parcial antes del cierre.</p>
                        </div>
                    )}

                    <div className={styles.buttonGroup}>
                        <button onClick={onClose} className={styles.btnCancel}>
                            Cancelar
                        </button>
                        <button
                            onClick={handleConfirmarCierre}
                            disabled={cargando}
                            className={styles.btnConfirm}
                            style={{ backgroundColor: datosPendiente ? '#dc2626' : undefined }}
                        >
                            {datosPendiente ? 'Regularizar y Desbloquear' : 'Cerrar Turno'}
                        </button>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default ModalCierreCaja;