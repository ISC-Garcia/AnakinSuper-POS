import React, { useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import styles from './ModalConfirmacion.module.css';

const ModalConfirmacion = ({ isOpen, onClose, onConfirm, mensaje }) => {
    const [isLoading, setIsLoading] = useState(false);

    if (!isOpen) return null;

    const handleConfirm = async () => {
        setIsLoading(true);
        try {
            await onConfirm();
        } finally {
            setIsLoading(false);
            onClose();
        }
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modalContainer}>
                <div className={styles.iconWrapper}>
                    <AlertTriangle size={32} />
                </div>
                <h2 className={styles.title}>¿Estás seguro?</h2>
                <p className={styles.message}>{mensaje}</p>

                <div className={styles.actionGroup}>
                    <button onClick={onClose} disabled={isLoading} className={styles.btnCancel}>
                        Cancelar
                    </button>
                    <button onClick={handleConfirm} disabled={isLoading} className={styles.btnConfirm}>
                        {isLoading ? 'Procesando...' : 'Sí, continuar'}
                    </button>
                </div>
            </div>
        </div>
    );
};
export default ModalConfirmacion;