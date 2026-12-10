import React, { useState, useEffect } from 'react';
import { X, Printer, Mail, Send, CheckCircle } from 'lucide-react';
import axios from 'axios';
import qz from 'qz-tray';
import toast from 'react-hot-toast';
import { obtenerClientePorId } from '../../services/clienteService';
import { obtenerEmpleadoPorId } from '../../services/empleadoService';
import styles from './ModalDetalleTicket.module.css';

const ModalDetalleTicket = ({ isOpen, onClose, ticket, correoPredefinido }) => {
    const [correo, setCorreo] = useState('');
    const [enviando, setEnviando] = useState(false);
    const [showInputCorreo, setShowInputCorreo] = useState(false);

    const [nombreCliente, setNombreCliente] = useState('Cargando...');
    const [nombreEmpleado, setNombreEmpleado] = useState('Cargando...');
    const [correoCliente, setCorreoCliente] = useState(null);

    useEffect(() => {
        if (isOpen && ticket) {
            if (correoPredefinido) {
                setCorreo(correoPredefinido);
                setShowInputCorreo(false);
            } else {
                setCorreo('');
                setShowInputCorreo(false);
            }
            cargarNombresCompletos(ticket.idCliente, ticket.idEmpleado);
        }
    }, [isOpen, ticket, correoPredefinido]);

    const cargarNombresCompletos = async (idCliente, idEmpleado) => {
        try {
            if (idEmpleado) {
                try {
                    const emp = await obtenerEmpleadoPorId(idEmpleado);
                    if (emp) {
                        setNombreEmpleado(`${emp.nombre} ${emp.apellidoPaterno} ${emp.apellidoMaterno || ''}`.trim());
                    } else {
                        setNombreEmpleado(`Empleado #${idEmpleado}`);
                    }
                } catch {
                    setNombreEmpleado(`Empleado #${idEmpleado}`);
                }
            } else {
                setNombreEmpleado('Desconocido');
            }

            if (idCliente && idCliente !== '1') {
                try {
                    const cli = await obtenerClientePorId(idCliente);
                    if (cli) {
                        setNombreCliente(`${cli.nombre} ${cli.apellidoPaterno} ${cli.apellidoMaterno || ''}`.trim());
                        if (cli.correo) setCorreoCliente(cli.correo);
                    } else {
                        setNombreCliente(`Cliente #${idCliente.split('-')[0]}`);
                        setCorreoCliente(null);
                    }
                } catch {
                    setNombreCliente(`Cliente #${idCliente.split('-')[0]}`);
                    setCorreoCliente(null);
                }
            } else {
                setNombreCliente('Público General');
                setCorreoCliente(null);
            }
        } catch (error) {
            setNombreEmpleado(`Empleado #${idEmpleado}`);
            setNombreCliente(idCliente && idCliente !== '1' ? `Cliente #${idCliente}` : 'Público General');
            setCorreoCliente(null);
        }
    };

    const handleEnviarCorreoCliente = async () => {
        if (!correoCliente) return toast.error("El cliente no tiene correo registrado.");
        setEnviando(true);
        toast.loading("Enviando al cliente...", { id: "mailToast" });
        try {
            const storage = JSON.parse(localStorage.getItem('anakins-auth-storage'));
            const token = storage?.state?.token;
            await axios.post(`/tickets/${ticket.idTicket}/enviar-correo`, { correo: correoCliente }, {
                headers: { Authorization: `Bearer ${token}` }
            });
            toast.success("Ticket enviado al correo del cliente.", { id: "mailToast" });
        } catch (error) {
            toast.error("Error al enviar el correo.", { id: "mailToast" });
        } finally {
            setEnviando(false);
        }
    };

    if (!isOpen || !ticket) return null;

    const handleImprimir = async () => {
        try {
            toast.loading("Enviando a impresora...", { id: "printToast" });
            const storage = JSON.parse(localStorage.getItem('anakins-auth-storage'));
            const token = storage?.state?.token;

            const response = await axios.get(`/tickets/${ticket.idTicket}/pdf`, {
                responseType: 'blob',
                headers: { Authorization: `Bearer ${token}` }
            });

            try {
                if (window.qz && qz.websocket) {
                    if (!qz.websocket.isActive()) await qz.websocket.connect();
                    const printerName = localStorage.getItem('anakins-printer') || 'POS-58';
                    const config = qz.configs.create(printerName);
                    const reader = new FileReader();
                    reader.readAsDataURL(response.data);
                    reader.onloadend = async () => {
                        const base64data = reader.result.split(',')[1];
                        await qz.print(config, [{ type: 'pdf', format: 'base64', data: base64data }]);
                        toast.success("Impreso exitosamente.", { id: "printToast" });
                    }
                    return;
                }
            } catch (qzError) {
                console.warn("QZ Tray inactivo.");
            }

            const pdfUrl = URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
            const printWindow = window.open(pdfUrl, '_blank');
            printWindow.onload = () => { printWindow.print(); };
            toast.success("Abriendo cuadro de impresión.", { id: "printToast" });

        } catch (error) {
            toast.error("Error al procesar la impresión.", { id: "printToast" });
        }
    };

    const handleEnviarCorreo = async () => {
        if (!correo) return toast.error("Ingrese un correo válido.");
        setEnviando(true);
        toast.loading("Enviando correo...", { id: "mailToast" });
        try {
            const storage = JSON.parse(localStorage.getItem('anakins-auth-storage'));
            const token = storage?.state?.token;

            await axios.post(`/tickets/${ticket.idTicket}/enviar-correo`, { correo }, {
                headers: { Authorization: `Bearer ${token}` }
            });

            toast.success("Ticket enviado al cliente.", { id: "mailToast" });
            setShowInputCorreo(false);
            if (!correoPredefinido) setCorreo('');
        } catch (error) {
            toast.error("Error al enviar el correo.", { id: "mailToast" });
        } finally {
            setEnviando(false);
        }
    };

    const pEfectivo = Number(ticket.pagoEfectivo) || 0;
    const pDebito = Number(ticket.pagoDebito) || 0;
    const pPuntos = Number(ticket.pagoPuntos) || 0;
    const mEntregado = Number(ticket.montoEntregado) || 0;
    const totalVta = Number(ticket.totalVenta) || 0;
    const descTotal = Number(ticket.descuentoTotal) || 0;

    let efectivoCalculo = pEfectivo;
    if (pEfectivo === 0 && pDebito === 0 && pPuntos === 0 && ticket.tipoPago === 'Efectivo') {
        efectivoCalculo = totalVta;
    }

    const cambio = (mEntregado - efectivoCalculo) > 0 ? (mEntregado - efectivoCalculo) : 0;

    return (
        <div className={`${styles.modalOverlay} no-print`}>
            <div className={styles.modalContainer}>

                {/* CABECERA */}
                <div className={`${styles.modalHeader} bg-slate-800`}>
                    <div className={styles.headerTitleGroup}>
                        <CheckCircle size={28} color="#10b981" />
                        <div>
                            <h2 className={styles.headerTitle}>Venta Exitosa - Folio #{ticket.idTicket}</h2>
                            <p style={{ margin: 0, fontSize: '13px', color: '#94a3b8' }}>¿Desea imprimir o enviar el comprobante?</p>
                        </div>
                    </div>
                    <div className={styles.headerActions}>
                        {correoCliente && !correoPredefinido && (
                            <button onClick={handleEnviarCorreoCliente} disabled={enviando} className={styles.btnSecondary} style={{ backgroundColor: '#3b82f6', color: 'white', borderColor: '#2563eb' }}>
                                <Mail size={18} /> Enviar al Cliente
                            </button>
                        )}
                        {correoPredefinido ? (
                            <button onClick={handleEnviarCorreo} disabled={enviando} className={styles.btnSecondary} style={{ backgroundColor: '#10b981', color: 'white', borderColor: '#059669' }}>
                                <Mail size={18} /> {enviando ? 'Enviando...' : `Enviar Ticket a: ${correoPredefinido}`}
                            </button>
                        ) : (
                            !showInputCorreo ? (
                                <button onClick={() => setShowInputCorreo(true)} className={styles.btnSecondary}>
                                    <Mail size={18} /> Enviar Ticket
                                </button>
                            ) : (
                                <div className={styles.emailGroup}>
                                    <input type="email" placeholder="cliente@correo.com" value={correo} onChange={e => setCorreo(e.target.value)} className={styles.emailInput} autoFocus />
                                    <button onClick={handleEnviarCorreo} disabled={enviando} className={styles.btnSend}><Send size={16} /></button>
                                    <button onClick={() => setShowInputCorreo(false)} className={styles.btnClose} style={{ padding: '4px', marginLeft: 0 }}><X size={18} /></button>
                                </div>
                            )
                        )}

                        <button onClick={handleImprimir} className={styles.btnPrimary}>
                            <Printer size={18} /> Imprimir
                        </button>
                        <button onClick={onClose} className={styles.btnClose} title="Cerrar ventana">
                            <X size={28} />
                        </button>
                    </div>
                </div>

                {/* INFORMACIÓN GENERAL */}
                <div className={`${styles.infoGrid} bg-slate-50`}>
                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Fecha y Hora</p>
                        <p className={styles.infoValue}>{ticket.fechaImpresion} {ticket.horaImpresion}</p>
                    </div>
                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Cajero (ID: {ticket.idEmpleado})</p>
                        <p className={styles.infoValue}>{nombreEmpleado}</p>
                    </div>
                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>
                            Cliente {ticket.idCliente && ticket.idCliente !== '1' ? `(ID: ${ticket.idCliente.split('-')[0]})` : ''}
                        </p>
                        <p className={styles.infoValue}>{nombreCliente}</p>
                    </div>
                    <div className={styles.infoBlock}>
                        <p className={styles.infoLabel}>Método Pago</p>
                        <span className={styles.badge}>{ticket.tipoPago}</span>
                        {ticket.tipoPago === 'Mixto' && (
                            <div style={{ fontSize: '11px', marginTop: '4px', color: '#64748b' }}>
                                {pEfectivo > 0 && <div>Efec: ${pEfectivo.toFixed(2)}</div>}
                                {pDebito > 0 && <div>Tarj: ${pDebito.toFixed(2)}</div>}
                                {pPuntos > 0 && <div>Pts: ${pPuntos.toFixed(2)}</div>}
                            </div>
                        )}
                    </div>
                </div>

                {/* TABLA DE PRODUCTOS */}
                <div className={styles.tableArea}>
                    <table className="modern-table w-full">
                        <thead>
                            <tr>
                                <th style={{ textAlign: 'center' }}>Cant.</th>
                                <th>Producto</th>
                                <th style={{ textAlign: 'right' }}>P. Unitario</th>
                                <th style={{ textAlign: 'right' }}>Subtotal</th>
                            </tr>
                        </thead>
                        <tbody>
                            {ticket.detalles?.map((dt) => {
                                const precioUnitario = Number(dt.precio) || 0;
                                const subtotalLinea = Number(dt.subtotal) || 0;
                                const descuentoLinea = Number(dt.descuentoAplicado) || 0;

                                return (
                                    <tr key={dt.idDetalle}>
                                        <td style={{ textAlign: 'center', fontWeight: 'bold' }}>{dt.cantidad}</td>
                                        <td>
                                            <div style={{ fontWeight: 'bold', color: '#0f172a' }}>{dt.producto?.nombre}</div>
                                            {descuentoLinea > 0 && (
                                                <div style={{ fontSize: '11px', color: '#059669' }}>Descuento aplicado: -${descuentoLinea.toFixed(2)}</div>
                                            )}
                                        </td>
                                        <td style={{ textAlign: 'right' }}>${precioUnitario.toFixed(2)}</td>
                                        <td style={{ textAlign: 'right', fontWeight: 'bold', color: '#0f172a' }}>${subtotalLinea.toFixed(2)}</td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                </div>

                {/* FOOTER TOTALES */}
                <div className={`${styles.modalFooter} bg-slate-50`}>
                    <div className={styles.footerContent}>
                        {descTotal > 0 && (
                            <div className={styles.savingsRow} style={{ marginBottom: '8px' }}>
                                <span>Ahorro Cliente:</span>
                                <span>-${descTotal.toFixed(2)}</span>
                            </div>
                        )}
                        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '13px', color: '#64748b', marginBottom: '4px', fontWeight: 'bold' }}>
                            <span>Efectivo Entregado:</span>
                            <span>${mEntregado.toFixed(2)}</span>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '13px', color: '#64748b', marginBottom: '8px', fontWeight: 'bold' }}>
                            <span>Cambio:</span>
                            <span>${cambio.toFixed(2)}</span>
                        </div>
                        <div className={styles.totalRow}>
                            <span className={styles.totalLabel}>TOTAL VENTA:</span>
                            <span className={styles.totalValue} style={{ color: '#4f46e5' }}>${totalVta.toFixed(2)}</span>
                        </div>
                    </div>
                </div>

            </div>
        </div>
    );
};

export default ModalDetalleTicket;