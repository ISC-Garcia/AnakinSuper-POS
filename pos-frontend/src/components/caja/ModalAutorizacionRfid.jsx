import React, { useState, useEffect, useRef } from 'react';
import { ShieldCheck, X, CreditCard, Loader2 } from 'lucide-react';
import { autorizarRfidCaja } from '../../services/cajaService';
import toast from 'react-hot-toast';
import styles from './ModalCaja.module.css';

const ModalAutorizacionRfid = ({ isOpen, onClose, onAutorizado, tituloOperacion = "Operación de Caja" }) => {
    const [rfid, setRfid] = useState('');
    const [loading, setLoading] = useState(false);
    const inputRef = useRef(null);

    useEffect(() => {
        if (isOpen) {
            setRfid('');
            setLoading(false);
            setTimeout(() => {
                if (inputRef.current) inputRef.current.focus();
            }, 150);
        }
    }, [isOpen]);

    if (!isOpen) return null;

    const handleSubmit = async (e) => {
        e.preventDefault();
        const rfidLimpio = rfid.trim();
        if (!rfidLimpio) return toast.error("Por favor escanee la tarjeta RFID.");

        setLoading(true);
        try {
            const data = await autorizarRfidCaja(rfidLimpio);
            if (data.autorizado) {
                toast.success(`Autorizado por: ${data.nombreAutorizador} (${data.rol})`);
                onAutorizado(data);
                onClose();
            }
        } catch (error) {
            toast.error(error.message || "Tarjeta no autorizada para esta operación.");
            setRfid('');
            if (inputRef.current) inputRef.current.focus();
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modalContainer} style={{ maxWidth: '420px' }}>
                <div className={styles.modalHeaderBlue} style={{ backgroundColor: '#0f172a' }}>
                    <ShieldCheck size={44} color="#818cf8" style={{ marginBottom: '8px' }} />
                    <h2 className={styles.modalTitle} style={{ fontSize: '20px' }}>Autorización Requerida</h2>
                    <p className={styles.modalSubtitle} style={{ color: '#94a3b8', fontSize: '13px' }}>
                        {tituloOperacion}
                    </p>
                </div>

                <div className={styles.modalBody} style={{ padding: '24px', textAlign: 'center' }}>
                    <p style={{ fontSize: '14px', color: '#475569', lineHeight: 1.5, margin: 0 }}>
                        Requiere autorización de <strong>Encargado</strong> o <strong>Gerente</strong>. Pase su tarjeta física RFID por el lector.
                    </p>

                    <form onSubmit={handleSubmit} style={{ width: '100%', marginTop: '16px' }}>
                        <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                            <CreditCard size={18} color="#6366f1" style={{ position: 'absolute', left: '12px' }} />
                            <input
                                ref={inputRef}
                                type="password"
                                placeholder="Escanee tarjeta RFID autorizadora..."
                                value={rfid}
                                onChange={(e) => setRfid(e.target.value)}
                                disabled={loading}
                                autoFocus
                                style={{
                                    paddingLeft: '38px',
                                    textAlign: 'center',
                                    letterSpacing: '2px',
                                    borderColor: '#6366f1'
                                }}
                            />
                        </div>

                        <div className={styles.buttonGroup} style={{ marginTop: '20px' }}>
                            <button
                                type="button"
                                onClick={onClose}
                                disabled={loading}
                                className={styles.btnCancel}
                            >
                                Cancelar
                            </button>
                            <button
                                type="submit"
                                disabled={loading || !rfid.trim()}
                                className={styles.btnConfirm}
                                style={{ backgroundColor: '#4f46e5' }}
                            >
                                {loading ? <Loader2 size={18} className="animate-spin" style={{ margin: '0 auto' }} /> : 'Validar'}
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    );
};

export default ModalAutorizacionRfid;