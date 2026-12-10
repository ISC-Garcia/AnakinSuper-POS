import React, { useState, useEffect } from 'react';
import { Banknote, AlertCircle } from 'lucide-react';
import { obtenerSaldoDiario, registrarOperacionCaja } from '../../services/cajaService';
import { useAuthStore } from '../../store/authStore';
import toast from 'react-hot-toast';
import qz from 'qz-tray';
import styles from './ModalCaja.module.css';

const ModalRetiro = ({ isOpen, onClose }) => {
    const { usuario } = useAuthStore();
    const [saldo, setSaldo] = useState(0);
    const [montoRetiro, setMontoRetiro] = useState('');
    const [cargando, setCargando] = useState(true);

    useEffect(() => {
        if (isOpen && usuario) {
            consultarSaldo();
        }
    }, [isOpen, usuario]);

    const consultarSaldo = async () => {
        setCargando(true);
        try {
            const saldoActual = await obtenerSaldoDiario(usuario.idEmpleado);
            setSaldo(saldoActual);
            if (saldoActual >= 5000) {
                setMontoRetiro('5000.00');
            } else {
                setMontoRetiro(Number(saldoActual).toFixed(2));
            }
        } catch (error) {
            toast.error("Error al consultar caja");
        } finally {
            setCargando(false);
        }
    };

    const handleConfirmarRetiro = async (e) => {
        e.preventDefault();
        const retiroNum = parseFloat(montoRetiro);

        if (isNaN(retiroNum) || retiroNum <= 0) return toast.error("Monto inválido.");
        if (retiroNum > saldo) return toast.error("Saldo insuficiente en caja.");

        try {
            const data = await registrarOperacionCaja(usuario.idEmpleado, retiroNum, 'Retiro');

            if (data.pdfBase64) {
                if (!qz.websocket.isActive()) {
                    await qz.websocket.connect();
                }
                const printerName = localStorage.getItem('anakins-printer') || 'POS-58';
                const config = qz.configs.create(printerName);

                await qz.print(config, [{ type: 'pdf', format: 'base64', data: data.pdfBase64 }]);
            }

            toast.success(`Retiro de $${retiroNum.toFixed(2)} registrado e impreso exitosamente.`);
            onClose();
        } catch (error) {
            toast.error(error.message || "Error al registrar retiro.");
        }
    };

    if (!isOpen) return null;

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modalContainer}>
                <div className={styles.modalHeaderGreen}>
                    <Banknote size={48} className={styles.headerIcon} />
                    <h2 className={styles.modalTitle}>Retiro de Efectivo</h2>
                    <p className={styles.modalSubtitleGreen}>Extracción de dinero de la caja</p>
                </div>

                <form onSubmit={handleConfirmarRetiro} className={styles.modalBody}>
                    {cargando ? (
                        <p className={styles.loadingText}>Consultando saldo...</p>
                    ) : (
                        <>
                            <div className={styles.saldoInline}>
                                <span>Saldo Actual:</span>
                                <span>${Number(saldo).toFixed(2)}</span>
                            </div>

                            <div className={styles.inputGroupRetiro}>
                                <label>Monto a Retirar ($)</label>
                                <input
                                    type="number"
                                    step="0.01"
                                    min="0.01"
                                    max={saldo}
                                    value={montoRetiro}
                                    onChange={(e) => setMontoRetiro(e.target.value)}
                                    className={styles.inputRetiro}
                                    autoFocus
                                />
                            </div>

                            {saldo >= 5000 && (
                                <div className={styles.alertBox}>
                                    <AlertCircle size={16} className={styles.alertIcon} />
                                    <span>Límite de seguridad de $5,000 excedido. Se sugiere retirar el excedente.</span>
                                </div>
                            )}

                            <div className={styles.buttonGroup}>
                                <button type="button" onClick={onClose} className={styles.btnCancel}>
                                    Cancelar
                                </button>
                                <button type="submit" className={styles.btnConfirmGreen}>
                                    Confirmar Retiro
                                </button>
                            </div>
                        </>
                    )}
                </form>
            </div>
        </div>
    );
};

export default ModalRetiro;