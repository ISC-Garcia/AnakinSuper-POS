import React, { useState } from 'react';
import { X, PackagePlus, Printer, FileText, Loader2 } from 'lucide-react';
import axios from 'axios';
import qz from 'qz-tray';
import toast from 'react-hot-toast';
import styles from './ModalDetalleCompra.module.css';

const ModalDetalleCompra = ({ isOpen, onClose, compra }) => {
    const [imprimiendo, setImprimiendo] = useState(false);

    if (!isOpen || !compra) return null;

    const handleImprimir = async () => {
        setImprimiendo(true);
        toast.loading("Generando documento de almacén...", { id: "printCompraToast" });

        try {
            const response = await axios.get(`/compras/${compra.idCompra}/pdf`, {
                responseType: 'blob'
            });

            try {
                if (window.qz && qz.websocket) {
                    if (!qz.websocket.isActive()) {
                        await qz.websocket.connect();
                    }
                    const printerName = localStorage.getItem('anakins-printer') || 'POS-58';
                    const config = qz.configs.create(printerName);
                    const reader = new FileReader();
                    reader.readAsDataURL(response.data);
                    reader.onloadend = async () => {
                        const base64data = reader.result.split(',')[1];
                        await qz.print(config, [{ type: 'pdf', format: 'base64', data: base64data }]);
                        toast.success("Impresión térmica enviada con éxito.", { id: "printCompraToast" });
                    };
                    return;
                }
            } catch (qzError) {
                console.warn("QZ Tray inactivo, usando visor alternativo del navegador.");
            }

            const pdfUrl = URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
            const printWindow = window.open(pdfUrl, '_blank');
            if (printWindow) {
                printWindow.onload = () => { printWindow.print(); };
                toast.success("Mostrando vista previa de impresión.", { id: "printCompraToast" });
            } else {
                const link = document.createElement('a');
                link.href = pdfUrl;
                link.download = `Orden_Abasto_${compra.idCompra}.pdf`;
                link.click();
                toast.success("Descargando archivo PDF.", { id: "printCompraToast" });
            }

        } catch (error) {
            toast.error("Error al obtener el PDF de abastecimiento.", { id: "printCompraToast" });
        } finally {
            setImprimiendo(false);
        }
    };

    const idProvCorto = compra.proveedor?.idProveedor
        ? (compra.proveedor.idProveedor.includes('-') ? compra.proveedor.idProveedor.split('-')[0] : compra.proveedor.idProveedor)
        : 'S/I';

    const nombreCompletoProv = compra.proveedor
        ? `${compra.proveedor.nombre || ''} ${compra.proveedor.apellidoPaterno || ''} ${compra.proveedor.apellidoMaterno || ''}`.trim()
        : 'Desconocido';

    const nombreCompletoEmp = compra.empleado
        ? `${compra.empleado.nombre || ''} ${compra.empleado.apellidoPaterno || ''} ${compra.empleado.apellidoMaterno || ''}`.trim()
        : 'Desconocido';

    return (
        <div className={`${styles.modalOverlay} no-print`}>
            <div className={styles.modalContainer} style={{ backgroundColor: '#ffffff', maxWidth: '850px' }}>

                <div className={styles.modalHeader}>
                    <div className={styles.headerTitleGroup}>
                        <PackagePlus size={24} className={styles.iconBlue} />
                        <h2 className={styles.headerTitle}>Comprobante de Ingreso de Almacén #{compra.idCompra}</h2>
                    </div>
                    <div className={styles.headerActions}>
                        <button onClick={handleImprimir} disabled={imprimiendo} className={styles.btnPrimary}>
                            {imprimiendo ? <Loader2 size={18} className="animate-spin" /> : <Printer size={18} />}
                            {imprimiendo ? 'Procesando...' : 'Imprimir PDF'}
                        </button>
                        <button onClick={onClose} className={styles.btnClose}>
                            <X size={28} />
                        </button>
                    </div>
                </div>

                <div className={styles.infoGrid}>
                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Fecha y Hora de Ingreso</p>
                        <p className={styles.infoValue}>{compra.fechaImpresion} {compra.horaImpresion}</p>
                    </div>

                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Socio Comercial (Proveedor)</p>
                        <p className={styles.infoValue} title={compra.proveedor?.idProveedor}>
                            [{idProvCorto}] {nombreCompletoProv}
                        </p>
                    </div>

                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Colaborador Receptor</p>
                        <p className={styles.infoValue}>
                            [ID: {compra.empleado?.idEmpleado}] {nombreCompletoEmp}
                        </p>
                    </div>
                </div>

                {compra.notas && (
                    <div style={{ padding: '12px 24px', backgroundColor: '#fffbeb', borderBottom: '1px solid #fde68a', display: 'flex', alignItems: 'center', gap: '8px', color: '#92400e', fontSize: '13px' }}>
                        <FileText size={16} />
                        <span><strong>Notas de la orden:</strong> {compra.notas}</span>
                    </div>
                )}

                <div className={styles.tableArea} style={{ backgroundColor: '#ffffff' }}>
                    <table className="modern-table w-full">
                        <thead>
                            <tr>
                                <th style={{ textAlign: 'center' }}>Cant.</th>
                                <th>Descripción del Producto</th>
                                <th style={{ textAlign: 'center' }}>Lote</th>
                                <th style={{ textAlign: 'center' }}>Caducidad</th>
                                <th style={{ textAlign: 'right' }}>Costo U.</th>
                                <th style={{ textAlign: 'right' }}>Subtotal</th>
                            </tr>
                        </thead>
                        <tbody>
                            {compra.detalles?.map((detalle) => (
                                <tr key={detalle.idDetalleCompra}>
                                    <td style={{ textAlign: 'center', fontWeight: 'bold', color: '#059669' }}>+{detalle.cantidad}</td>
                                    <td>
                                        <div style={{ fontWeight: 'bold', color: '#0f172a' }}>{detalle.producto?.nombre}</div>
                                        <div style={{ fontSize: '11px', color: '#64748b', fontFamily: 'monospace' }}>{detalle.producto?.codigoBarras}</div>
                                    </td>
                                    <td style={{ textAlign: 'center' }}>
                                        <span style={{ padding: '3px 8px', borderRadius: '6px', background: '#f1f5f9', fontWeight: 'bold', fontSize: '12px', color: '#4f46e5' }}>
                                            {detalle.idLote ? `#${detalle.idLote}` : 'Lote s/n'}
                                        </span>
                                    </td>
                                    <td style={{ textAlign: 'center', fontSize: '12px', fontWeight: '600', color: '#334155' }}>
                                        {detalle.fechaCaducidad || 'N/D'}
                                    </td>
                                    <td style={{ textAlign: 'right' }}>${detalle.precio?.toFixed(2)}</td>
                                    <td style={{ textAlign: 'right', fontWeight: 'bold' }}>${(detalle.cantidad * detalle.precio).toFixed(2)}</td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>

                <div className={styles.modalFooter}>
                    <div className={styles.footerContent}>
                        <div className={styles.totalRow}>
                            <span className={styles.totalLabel}>TOTAL INVERTIDO:</span>
                            <span className={styles.totalValueDanger}>${compra.totalCompra?.toFixed(2)}</span>
                        </div>
                    </div>
                </div>

            </div>
        </div>
    );
};

export default ModalDetalleCompra;