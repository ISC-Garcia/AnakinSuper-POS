import React, { useState, useEffect, useRef } from 'react';
import { ShoppingCart, Trash2, CheckCircle, Receipt, Search, CreditCard, UserCheck, XCircle, Coins, Star, Split, AlertTriangle, X, Lock } from 'lucide-react';
import { obtenerProductos } from '../../services/productoService';
import { registrarVenta } from '../../services/ventaService';
import { buscarClientePorTarjeta } from '../../services/clienteService';
import { buscarEmpleadoPorTarjeta } from '../../services/empleadoService';
import { obtenerSaldoDiario, verificarCierrePendiente } from '../../services/cajaService';
import { useCartStore } from '../../store/cartStore';
import { useAuthStore } from '../../store/authStore';
import ModalDetalleTicket from './ModalDetalleTicket';
import ModalLotes from '../productos/ModalLotes';
import ModalCierreCaja from '../caja/ModalCierreCaja';
import toast from 'react-hot-toast';
import styles from './ModuloVentas.module.css';

const ModuloVentas = () => {
    const { carrito, agregarProducto, actualizarCantidad, eliminarProducto, limpiarCarrito, obtenerTotal } = useCartStore();
    const { usuario } = useAuthStore();
    const totales = obtenerTotal();

    const [productos, setProductos] = useState([]);
    const [busqueda, setBusqueda] = useState('');

    const [metodoPago, setMetodoPago] = useState('Efectivo');
    const [montoEfectivo, setMontoEfectivo] = useState('');
    const [montoTarjeta, setMontoTarjeta] = useState('');
    const [montoPuntos, setMontoPuntos] = useState('');
    const [billeteRecibido, setBilleteRecibido] = useState('');

    const [rfidEscaneado, setRfidEscaneado] = useState('');
    const [clienteActual, setClienteActual] = useState(null);

    const [ticketReciente, setTicketReciente] = useState(null);
    const [isTicketModalOpen, setIsTicketModalOpen] = useState(false);
    const [isLotesModalOpen, setIsLotesModalOpen] = useState(false);
    const [isCierreModalOpen, setIsCierreModalOpen] = useState(false);
    const [productoLotes, setProductoLotes] = useState(null);
    const [correoTicket, setCorreoTicket] = useState('');

    const [alertaExcesoEfectivo, setAlertaExcesoEfectivo] = useState(null);
    const [mostrarBannerExceso, setMostrarBannerExceso] = useState(false);
    const [bloqueoCajaPendiente, setBloqueoCajaPendiente] = useState(null);

    const searchInputRef = useRef(null);
    const rfidInputRef = useRef(null);

    useEffect(() => {
        cargarInventario();
        verificarEfectivoCaja();
        comprobarCierreAnterior();
        if (searchInputRef.current) searchInputRef.current.focus();
    }, []);

    useEffect(() => {
        setMontoEfectivo('');
        setMontoTarjeta('');
        setMontoPuntos('');
        setBilleteRecibido('');
    }, [metodoPago, totales.totalFinal]);

    const comprobarCierreAnterior = async () => {
        if (!usuario?.idEmpleado) return;
        const res = await verificarCierrePendiente(usuario.idEmpleado);
        if (res && res.bloqueado) {
            setBloqueoCajaPendiente(res);
        } else {
            setBloqueoCajaPendiente(null);
        }
    };

    const verificarEfectivoCaja = async () => {
        if (!usuario?.idEmpleado) return;
        try {
            const saldoActual = await obtenerSaldoDiario(usuario.idEmpleado);
            if (saldoActual >= 5000) {
                setAlertaExcesoEfectivo(saldoActual);
                setMostrarBannerExceso(true);
            } else {
                setMostrarBannerExceso(false);
            }
        } catch (e) {
            console.error("No se pudo verificar saldo para alerta", e);
        }
    };

    const advertirMedicamentoControlado = (prod) => {
        const esFarmacia = prod.categoria === 'Farmacia';
        const requiere = prod.receta === 'S' || prod.receta === 's';
        if (esFarmacia && requiere) {
            toast((t) => (
                <div style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                    <span style={{ fontSize: '22px' }}>💊</span>
                    <div>
                        <strong style={{ display: 'block', color: '#991b1b', marginBottom: '2px' }}>
                            ATENCIÓN - MEDICAMENTO CONTROLADO:
                        </strong>
                        <span>Solicite y retenga la receta médica del cliente antes de entregar el producto.</span>
                    </div>
                </div>
            ), {
                duration: 6000,
                style: {
                    background: '#fff1f2',
                    color: '#991b1b',
                    border: '2px solid #f43f5e',
                    padding: '14px 18px',
                    borderRadius: '12px',
                    fontWeight: '600',
                    fontSize: '13px',
                    maxWidth: '480px',
                    boxShadow: '0 10px 15px -3px rgba(244, 63, 94, 0.25)'
                }
            });
        }
    };

    const despacharProductoAlCarrito = (prod) => {
        if (bloqueoCajaPendiente) {
            return toast.error("Caja bloqueada. Regularice su corte de caja anterior primero.");
        }
        agregarProducto(prod);
        advertirMedicamentoControlado(prod);
    };

    useEffect(() => {
        let buffer = '';
        let timeout = null;

        const handleKeyDown = async (e) => {
            if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA' || e.target.tagName === 'SELECT') return;

            if (e.key === 'Enter') {
                if (buffer.length > 5) {
                    const esTarjeta = buffer.startsWith('000') || buffer.length === 10;

                    if (esTarjeta) {
                        const cliente = await buscarClientePorTarjeta(buffer);
                        if (cliente) {
                            setClienteActual(cliente);
                            toast.success(`Cliente vinculado: ${cliente.nombre}`);
                        } else {
                            toast.error("Tarjeta no reconocida.");
                        }
                    } else {
                        const prod = productos.find(p => p.codigoBarras === buffer);
                        if (prod) {
                            despacharProductoAlCarrito(prod);
                        } else {
                            toast.error(`Producto no encontrado: ${buffer}`);
                        }
                    }
                }
                buffer = '';
            } else {
                if (e.key !== 'Shift') {
                    buffer += e.key;
                }
                clearTimeout(timeout);
                timeout = setTimeout(() => {
                    buffer = '';
                }, 100);
            }
        };

        window.addEventListener('keydown', handleKeyDown);
        return () => window.removeEventListener('keydown', handleKeyDown);
    }, [productos, bloqueoCajaPendiente]);

    const cargarInventario = async () => {
        try {
            const data = await obtenerProductos();
            setProductos(data || []);
        } catch (error) {
            console.error("Error al cargar inventario:", error);
        }
    };

    const handleScannerSubmit = (e) => {
        e.preventDefault();
        if (!busqueda.trim()) return;

        const productoEscaneado = productos.find(p => p.codigoBarras === busqueda.trim());

        if (productoEscaneado) {
            despacharProductoAlCarrito(productoEscaneado);
            toast.success(`Agregado: ${productoEscaneado.nombre}`);
            setBusqueda('');
        } else {
            if (busqueda.length > 4 && !isNaN(busqueda)) {
                toast.error(`Producto no encontrado o sin stock: ${busqueda}`);
                setBusqueda('');
            }
        }
        if (searchInputRef.current) searchInputRef.current.focus();
    };

    const handleScannerRfid = async (e) => {
        e.preventDefault();
        const uid = rfidInputRef.current ? rfidInputRef.current.value.trim() : rfidEscaneado.trim();
        if (!uid) return;

        const empleadoEscaneado = await buscarEmpleadoPorTarjeta(uid);

        if (empleadoEscaneado) {
            if (usuario.tipo === 'Empleado') {
                if (empleadoEscaneado.tipo === 'Gerente' || empleadoEscaneado.tipo === 'Encargado') {
                    useCartStore.getState().setModoVenta('EMPLEADO', empleadoEscaneado);
                    toast.success(`Descuento autorizado por ${empleadoEscaneado.nombre}.`);
                } else {
                    toast.error("Autorización denegada: Requiere tarjeta de Gerente o Encargado.");
                }
            } else {
                useCartStore.getState().setModoVenta('EMPLEADO', empleadoEscaneado);
                toast.success(`Modo Empleado Activado: ${empleadoEscaneado.nombre}.`);
            }
            setRfidEscaneado('');
            return;
        }

        const cliente = await buscarClientePorTarjeta(uid);
        if (cliente) {
            setClienteActual(cliente);
            toast.success(`Cliente vinculado: ${cliente.nombre}. Puntos acumulados: $${cliente.puntos.toFixed(2)}`);
        } else {
            toast.error("Tarjeta no reconocida en el sistema.");
        }
        setRfidEscaneado('');
    };

    const desvincularCliente = () => {
        setClienteActual(null);
        if (metodoPago === 'Membresia') setMetodoPago('Efectivo');
        setMontoEfectivo('');
        setMontoTarjeta('');
        setMontoPuntos('');
        setBilleteRecibido('');
    };

    const handleConfirmarVenta = async () => {
        if (bloqueoCajaPendiente) {
            return toast.error("No se pueden registrar ventas hasta regularizar el corte de caja pendiente.");
        }
        if (carrito.length === 0) return toast.error("El carrito está vacío.");

        let pEf = 0, pDeb = 0, pPts = 0;
        let mEntregado = 0;

        if (metodoPago === 'Efectivo') {
            pEf = totales.totalFinal;
            mEntregado = parseFloat(billeteRecibido);
            if (isNaN(mEntregado) || mEntregado < pEf) {
                return toast.error(`Debe ingresar cuánto efectivo entregó el cliente (Mínimo $${pEf.toFixed(2)}).`);
            }
        } else if (metodoPago === 'Debito') {
            pDeb = totales.totalFinal;
            mEntregado = totales.totalFinal;
        } else if (metodoPago === 'Membresia') {
            if (!clienteActual) return toast.error("Se requiere vincular un cliente para cobrar con puntos.");
            pPts = totales.totalFinal;
            mEntregado = totales.totalFinal;
            if (clienteActual.puntos < pPts) {
                return toast.error(`Puntos insuficientes. El cliente solo tiene: $${clienteActual.puntos.toFixed(2)} pts.`);
            }
        } else if (metodoPago === 'Mixto') {
            pEf = parseFloat(montoEfectivo) || 0;
            pDeb = parseFloat(montoTarjeta) || 0;
            pPts = parseFloat(montoPuntos) || 0;

            const sumaPagos = parseFloat((pEf + pDeb + pPts).toFixed(2));
            const diferencia = Math.abs(sumaPagos - totales.totalFinal);

            if (diferencia >= 0.01) {
                return toast.error(`La suma de los montos ($${sumaPagos.toFixed(2)}) no cuadra con el total ($${totales.totalFinal.toFixed(2)}).`);
            }

            if (pPts > 0) {
                if (!clienteActual) return toast.error("Se requiere vincular un cliente para cobrar la parte con puntos.");
                if (clienteActual.puntos < pPts) {
                    return toast.error(`Puntos insuficientes. El cliente solo tiene: $${clienteActual.puntos.toFixed(2)} pts.`);
                }
            }

            if (pEf > 0) {
                mEntregado = parseFloat(billeteRecibido);
                if (isNaN(mEntregado) || mEntregado < pEf) {
                    return toast.error(`Asignó $${pEf.toFixed(2)} en efectivo. Ingrese el billete recibido para calcular el cambio.`);
                }
            } else {
                mEntregado = sumaPagos;
            }
        }

        const modoVentaActual = useCartStore.getState().modoVenta;

        const ventaRequest = {
            idEmpleado: usuario?.idEmpleado || 1,
            idCliente: clienteActual ? clienteActual.idCliente : null,
            tipoPago: metodoPago,
            montoEntregado: parseFloat(mEntregado.toFixed(2)),
            pagoEfectivo: parseFloat(pEf.toFixed(2)),
            pagoDebito: parseFloat(pDeb.toFixed(2)),
            pagoPuntos: parseFloat(pPts.toFixed(2)),
            items: carrito.map(item => ({
                codigoBarras: item.codigoBarras,
                cantidad: item.cantidad,
                precio: modoVentaActual === 'EMPLEADO' ? item.precioEmpleado : item.precioInvitado
            }))
        };

        try {
            const ticketGenerado = await registrarVenta(ventaRequest);
            toast.success("¡Venta registrada exitosamente!");

            setTicketReciente(ticketGenerado);
            setCorreoTicket(clienteActual?.correo || '');
            setIsTicketModalOpen(true);

            limpiarCarrito();
            setBilleteRecibido('');
            setMontoEfectivo('');
            setMontoTarjeta('');
            setMontoPuntos('');
            setMetodoPago('Efectivo');
            desvincularCliente();
            cargarInventario();
            verificarEfectivoCaja();
            if (searchInputRef.current) searchInputRef.current.focus();
        } catch (error) {
            toast.error(error.message || "Error al procesar la venta.", { duration: 5000 });
            comprobarCierreAnterior();
        }
    };

    const verLotes = (e, prod) => {
        e.stopPropagation();
        setProductoLotes(prod);
        setIsLotesModalOpen(true);
    };

    const normalizar = (txt) => (txt || '').normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

    const productosFiltrados = productos.filter(p => {
        const termino = normalizar(busqueda);
        return normalizar(p.nombre).includes(termino) ||
            (p.codigoBarras && p.codigoBarras.includes(busqueda.trim())) ||
            (p.subcategoriaMedica && normalizar(p.subcategoriaMedica).includes(termino));
    });

    const btnPayBase = { padding: '8px', borderRadius: '6px', border: '1px solid var(--border-light)', background: 'var(--bg-surface)', cursor: 'pointer', fontWeight: 'bold', color: 'var(--text-secondary)', transition: 'all 0.2s', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '6px', fontSize: '12px' };
    const btnPayActive = { ...btnPayBase, border: '2px solid var(--primary-color)', background: 'var(--primary-glow)', color: 'var(--primary-color)' };

    const montoACubrirEfectivo = metodoPago === 'Efectivo' ? totales.totalFinal : (parseFloat(montoEfectivo) || 0);
    const requiereEfectivoFisico = metodoPago === 'Efectivo' || (metodoPago === 'Mixto' && montoACubrirEfectivo > 0);
    const cambioACalcular = Math.max(0, (parseFloat(billeteRecibido) || 0) - montoACubrirEfectivo);

    return (
        <div className={styles.posLayout} style={{ position: 'relative' }}>

            {/* OVERLAY BLOQUEANTE DE CIERRE PENDIENTE: Oculto cuando el modal de corte está visible */}
            {bloqueoCajaPendiente && !isCierreModalOpen && (
                <div style={{
                    position: 'absolute',
                    top: 0, left: 0, right: 0, bottom: 0,
                    backgroundColor: 'rgba(15, 23, 42, 0.85)',
                    backdropFilter: 'blur(8px)',
                    zIndex: 10000,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    padding: '24px'
                }}>
                    <div style={{
                        background: '#ffffff',
                        borderRadius: '20px',
                        maxWidth: '520px',
                        width: '100%',
                        padding: '36px',
                        textAlign: 'center',
                        boxShadow: '0 25px 50px -12px rgba(0,0,0,0.5)',
                        border: '2px solid #f43f5e'
                    }}>
                        <div style={{
                            width: '72px',
                            height: '72px',
                            borderRadius: '50%',
                            backgroundColor: '#ffe4e6',
                            color: '#e11d48',
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'center',
                            margin: '0 auto 20px auto'
                        }}>
                            <Lock size={36} />
                        </div>
                        <h2 style={{ fontSize: '22px', fontWeight: '900', color: '#0f172a', marginBottom: '8px' }}>
                            Turno Bloqueado por Corte Pendiente
                        </h2>
                        <p style={{ fontSize: '14px', color: '#475569', lineHeight: 1.6, marginBottom: '20px' }}>
                            {bloqueoCajaPendiente.mensaje}
                        </p>
                        <div style={{
                            background: '#f8fafc',
                            border: '1px solid #e2e8f0',
                            borderRadius: '12px',
                            padding: '16px',
                            marginBottom: '24px',
                            display: 'flex',
                            justifyContent: 'space-around'
                        }}>
                            <div>
                                <span style={{ fontSize: '11px', color: '#64748b', fontWeight: 'bold' }}>FECHA SIN CORTE</span>
                                <p style={{ fontSize: '16px', fontWeight: '800', color: '#0f172a', margin: 0 }}>{bloqueoCajaPendiente.fechaPendiente}</p>
                            </div>
                            <div>
                                <span style={{ fontSize: '11px', color: '#64748b', fontWeight: 'bold' }}>EFECTIVO REGISTRADO</span>
                                <p style={{ fontSize: '16px', fontWeight: '900', color: '#059669', margin: 0 }}>${Number(bloqueoCajaPendiente.montoPendiente).toFixed(2)}</p>
                            </div>
                        </div>
                        <button
                            type="button"
                            onClick={() => setIsCierreModalOpen(true)}
                            style={{
                                width: '100%',
                                padding: '16px',
                                background: 'linear-gradient(135deg, #e11d48, #be123c)',
                                color: '#ffffff',
                                border: 'none',
                                borderRadius: '12px',
                                fontWeight: '800',
                                fontSize: '15px',
                                cursor: 'pointer',
                                boxShadow: '0 8px 16px rgba(225, 29, 72, 0.3)'
                            }}
                        >
                            Realizar Corte de Turno Ahora
                        </button>
                    </div>
                </div>
            )}

            {/* BANNER ALERTA EXCESO EFECTIVO */}
            {mostrarBannerExceso && alertaExcesoEfectivo && (
                <div style={{
                    position: 'absolute',
                    top: '16px',
                    left: '50%',
                    transform: 'translateX(-50%)',
                    zIndex: 9999,
                    width: '90%',
                    maxWidth: '850px',
                    background: '#fef2f2',
                    border: '2px solid #ef4444',
                    borderRadius: '12px',
                    padding: '16px 20px',
                    boxShadow: '0 20px 25px -5px rgba(239, 68, 68, 0.3)',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: '16px',
                    animation: 'slideDown 0.3s ease-out'
                }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '14px' }}>
                        <div style={{ background: '#fee2e2', padding: '10px', borderRadius: '50%', color: '#dc2626' }}>
                            <AlertTriangle size={30} />
                        </div>
                        <div>
                            <h3 style={{ margin: 0, color: '#991b1b', fontSize: '16px', fontWeight: '800' }}>
                                ALERTA DE SEGURIDAD: LÍMITE DE EFECTIVO EXCEDIDO
                            </h3>
                            <p style={{ margin: '4px 0 0 0', color: '#b91c1c', fontSize: '13px', fontWeight: '500' }}>
                                El saldo en su caja asciende a <strong>${Number(alertaExcesoEfectivo).toFixed(2)} MXN</strong>, superando el tope reglamentario de $5,000 MXN. Por protocolo de seguridad, realice un retiro parcial de inmediato.
                            </p>
                        </div>
                    </div>
                    <button
                        onClick={() => setMostrarBannerExceso(false)}
                        style={{
                            background: 'transparent',
                            border: 'none',
                            color: '#991b1b',
                            cursor: 'pointer',
                            padding: '6px',
                            borderRadius: '6px',
                            display: 'flex'
                        }}
                        title="Cerrar advertencia"
                    >
                        <X size={22} />
                    </button>
                </div>
            )}

            <div className={styles.posCatalog}>
                <div className={styles.catalogHeader} style={{ padding: '12px 20px' }}>
                    <h2 style={{ fontSize: '18px' }}>Catálogo</h2>
                    <form onSubmit={handleScannerSubmit} style={{ display: 'flex', alignItems: 'center', gap: '8px', background: 'var(--bg-main)', border: '1px solid var(--border-light)', borderRadius: 'var(--radius-md)', padding: '2px 10px' }}>
                        <Search size={16} color="var(--text-light)" />
                        <input
                            ref={searchInputRef}
                            type="text"
                            placeholder="Escanea o busca producto..."
                            style={{ border: 'none', outline: 'none', background: 'transparent', padding: '6px 4px', width: '220px', fontSize: '13px' }}
                            value={busqueda}
                            onChange={(e) => setBusqueda(e.target.value)}
                        />
                        <button type="submit" style={{ display: 'none' }}>Buscar</button>
                    </form>
                </div>

                <div className={styles.productGrid} style={{ padding: '16px', gap: '12px' }}>
                    {productosFiltrados.map(prod => (
                        <div key={prod.idProducto} className={styles.productCard} style={{ height: '120px', padding: '12px' }} onClick={() => { despacharProductoAlCarrito(prod); if (searchInputRef.current) searchInputRef.current.focus(); }}>
                            <div>
                                <span className={styles.pcCode}>{prod.codigoBarras}</span>
                                <h3 className={styles.pcTitle} style={{ margin: '4px 0', fontSize: '13px' }}>{prod.nombre} {prod.concentracionProducto}</h3>
                            </div>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end' }}>
                                <span className={styles.pcPrice} style={{ fontSize: '18px' }}>${prod.precioInvitado?.toFixed(2)}</span>
                                <span className={prod.stock > 5 ? styles.stockOk : styles.stockLow} onClick={(e) => verLotes(e, prod)} style={{ cursor: 'help' }}>
                                    Stock: {prod.stock}
                                </span>
                            </div>
                        </div>
                    ))}
                </div>
            </div>

            <div className={styles.posCart}>
                <div className={styles.cartHeader} style={{ padding: '12px 20px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <Receipt size={18} />
                        <h2 style={{ fontSize: '15px', margin: 0 }}>Ticket Actual</h2>
                    </div>
                    {carrito.length > 0 && (
                        <button onClick={limpiarCarrito} style={{ background: 'none', border: 'none', color: '#fca5a5', cursor: 'pointer', fontWeight: 'bold', fontSize: '13px' }}>
                            Vaciar
                        </button>
                    )}
                </div>

                <div className={styles.cartItemsContainer} style={{ minHeight: '28%' }}>
                    {carrito.length === 0 ? (
                        <div style={{ textAlign: 'center', color: 'var(--text-light)', marginTop: '20px' }}>
                            <ShoppingCart size={36} style={{ margin: '0 auto', opacity: 0.3 }} />
                            <p style={{ marginTop: '6px', fontSize: '13px' }}>Escanee productos para iniciar</p>
                        </div>
                    ) : (
                        carrito.map(item => (
                            <div key={item.codigoBarras} className={styles.cartItem} style={{ padding: '8px 16px' }}>
                                <div className={styles.ciInfo}>
                                    <h4 style={{ fontSize: '13px', margin: 0 }}>{item.nombre}</h4>
                                    <p style={{ fontSize: '10px', color: 'var(--text-light)', margin: '2px 0' }}>
                                        Cód: {item.codigoBarras} | IVA: {parseFloat(item.tasaIva) > 0 ? '16%' : 'Exento'}
                                    </p>
                                    <p style={{ fontSize: '11px', margin: 0 }}>${item.precioInvitado?.toFixed(2)} c/u</p>
                                </div>
                                <div className={styles.ciActions} style={{ gap: '8px' }}>
                                    <input
                                        type="number" min="1"
                                        className={styles.qtyInput}
                                        style={{ padding: '4px', width: '45px', fontSize: '12px' }}
                                        value={item.cantidad}
                                        onChange={(e) => actualizarCantidad(item.codigoBarras, parseInt(e.target.value) || 1)}
                                    />
                                    <span style={{ fontWeight: 'bold', width: '55px', textAlign: 'right', fontSize: '13px' }}>
                                        ${(item.precioInvitado * item.cantidad).toFixed(2)}
                                    </span>
                                    <button onClick={() => eliminarProducto(item.codigoBarras)} style={{ background: 'none', border: 'none', color: 'var(--danger)', cursor: 'pointer', padding: 0 }}>
                                        <Trash2 size={16} />
                                    </button>
                                </div>
                            </div>
                        ))
                    )}
                </div>

                <div className={styles.cartTotals} style={{ padding: '14px', borderTop: '2px solid var(--border-light)', display: 'flex', flexDirection: 'column', gap: '10px' }}>

                    {!clienteActual ? (
                        <div style={{ background: 'var(--bg-main)', border: '1px dashed var(--primary-color)', borderRadius: '6px', padding: '8px' }}>
                            <form onSubmit={handleScannerRfid} style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                <CreditCard size={16} color="var(--primary-color)" />
                                <input
                                    ref={rfidInputRef}
                                    type="password"
                                    placeholder="Escanee tarjeta física del cliente..."
                                    style={{ border: 'none', outline: 'none', background: 'transparent', width: '100%', fontSize: '13px' }}
                                    value={rfidEscaneado}
                                    onChange={(e) => setRfidEscaneado(e.target.value)}
                                />
                                <button type="submit" style={{ display: 'none' }}>Buscar</button>
                            </form>
                        </div>
                    ) : (
                        <div style={{ background: '#ecfdf5', border: '1px solid #a7f3d0', borderRadius: '6px', padding: '8px 10px', display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                            <div style={{ display: 'flex', gap: '8px', color: '#047857' }}>
                                <UserCheck size={18} style={{ marginTop: '2px', flexShrink: 0 }} />
                                <div style={{ display: 'flex', flexDirection: 'column', gap: '2px' }}>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: '6px', flexWrap: 'wrap' }}>
                                        <span style={{ fontSize: '12px', fontWeight: 'bold' }}>
                                            {clienteActual.nombre} {clienteActual.apellidoPaterno}
                                        </span>
                                        <span style={{ fontSize: '10px', fontWeight: 'bold', backgroundColor: '#d1fae5', padding: '1px 5px', borderRadius: '4px' }}>
                                            <Star size={10} style={{ display: 'inline', marginBottom: '-2px', marginRight: '2px' }} />
                                            ${clienteActual.puntos?.toFixed(2)} pts
                                        </span>
                                    </div>
                                    <span style={{ fontSize: '10px', color: '#065f46' }}>{clienteActual.correo}</span>
                                </div>
                            </div>
                            <button onClick={desvincularCliente} style={{ background: 'none', border: 'none', cursor: 'pointer', color: 'var(--danger)', padding: 0 }} title="Quitar Cliente">
                                <XCircle size={16} />
                            </button>
                        </div>
                    )}

                    <div style={{ background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: '6px', padding: '8px 10px', fontSize: '11px', display: 'flex', flexDirection: 'column', gap: '3px' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', color: '#64748b' }}>
                            <span>Subtotal Bruto:</span>
                            <span>${totales.subtotal.toFixed(2)}</span>
                        </div>
                        {totales.descuento > 0 && (
                            <div style={{ display: 'flex', justifyContent: 'space-between', color: 'var(--success)', fontWeight: 'bold' }}>
                                <span>Descuento Aplicado:</span>
                                <span>-${totales.descuento.toFixed(2)}</span>
                            </div>
                        )}
                        <div style={{ display: 'flex', justifyContent: 'space-between', color: '#475569' }}>
                            <span>Base Gravable (16%):</span>
                            <span>${totales.baseGravable16.toFixed(2)}</span>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', color: '#475569' }}>
                            <span>IVA Trasladado (16%):</span>
                            <span>${totales.iva16.toFixed(2)}</span>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', color: '#475569' }}>
                            <span>Artículos Tasa 0% / Exentos:</span>
                            <span>${totales.exentoTasaCero.toFixed(2)}</span>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderTop: '1px dashed #cbd5e1', paddingTop: '4px', marginTop: '2px' }}>
                            <span style={{ fontWeight: '800', color: '#0f172a', fontSize: '12px' }}>TOTAL A PAGAR:</span>
                            <span style={{ fontSize: '22px', fontWeight: '900', color: 'var(--primary)' }}>
                                ${totales.totalFinal.toFixed(2)}
                            </span>
                        </div>
                    </div>

                    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: '6px' }}>
                        <button style={metodoPago === 'Efectivo' ? btnPayActive : btnPayBase} onClick={() => setMetodoPago('Efectivo')}>
                            <Coins size={14} /> Efectivo
                        </button>
                        <button style={metodoPago === 'Debito' ? btnPayActive : btnPayBase} onClick={() => setMetodoPago('Debito')}>
                            <CreditCard size={14} /> Tarjeta
                        </button>
                        {clienteActual ? (
                            <button style={metodoPago === 'Membresia' ? btnPayActive : btnPayBase} onClick={() => setMetodoPago('Membresia')}>
                                <Star size={14} /> Puntos
                            </button>
                        ) : (
                            <button disabled style={{ ...btnPayBase, opacity: 0.4, cursor: 'not-allowed' }}>
                                <Star size={14} /> Puntos
                            </button>
                        )}
                        <button style={metodoPago === 'Mixto' ? btnPayActive : btnPayBase} onClick={() => setMetodoPago('Mixto')}>
                            <Split size={14} /> Mixto
                        </button>
                    </div>

                    {metodoPago === 'Mixto' && (
                        <div style={{ padding: '8px', backgroundColor: '#f8fafc', borderRadius: '6px', border: '1px solid #cbd5e1' }}>
                            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: '6px' }}>
                                <div>
                                    <label style={{ fontSize: '10px', fontWeight: '600', color: '#475569' }}>Efectivo:</label>
                                    <input type="number" min="0" step="0.01" className={styles.checkoutInput} style={{ padding: '4px', fontSize: '12px' }} placeholder="$0.00" value={montoEfectivo} onChange={(e) => setMontoEfectivo(e.target.value)} />
                                </div>
                                <div>
                                    <label style={{ fontSize: '10px', fontWeight: '600', color: '#475569' }}>Tarjeta:</label>
                                    <input type="number" min="0" step="0.01" className={styles.checkoutInput} style={{ padding: '4px', fontSize: '12px' }} placeholder="$0.00" value={montoTarjeta} onChange={(e) => setMontoTarjeta(e.target.value)} />
                                </div>
                                <div>
                                    <label style={{ fontSize: '10px', fontWeight: '600', color: clienteActual ? 'var(--warning-text)' : '#94a3b8' }}>Puntos:</label>
                                    <input type="number" disabled={!clienteActual} min="0" step="0.01" className={styles.checkoutInput} style={{ padding: '4px', fontSize: '12px' }} placeholder="$0.00" value={montoPuntos} onChange={(e) => setMontoPuntos(e.target.value)} />
                                </div>
                            </div>
                            {(() => {
                                const suma = (parseFloat(montoEfectivo) || 0) + (parseFloat(montoTarjeta) || 0) + (parseFloat(montoPuntos) || 0);
                                const resta = parseFloat((totales.totalFinal - suma).toFixed(2));
                                const esCorrecto = Math.abs(resta) < 0.01;
                                return (
                                    <div style={{ marginTop: '6px', textAlign: 'right', fontSize: '11px', fontWeight: 'bold', color: esCorrecto ? 'var(--success)' : 'var(--danger)' }}>
                                        {esCorrecto ? 'Montos cuadrados' : (resta > 0 ? `Faltan: $${resta.toFixed(2)}` : `Sobran: $${Math.abs(resta).toFixed(2)}`)}
                                    </div>
                                );
                            })()}
                        </div>
                    )}

                    {requiereEfectivoFisico && (
                        <div style={{ background: '#ecfdf5', padding: '8px 10px', borderRadius: '6px', border: '1px solid #a7f3d0', display: 'flex', alignItems: 'center', gap: '8px' }}>
                            <div style={{ flex: 1 }}>
                                <label style={{ display: 'block', fontSize: '10px', fontWeight: 'bold', color: '#065f46', marginBottom: '2px' }}>Billete Recibido:</label>
                                <div style={{ display: 'flex', gap: '4px' }}>
                                    <input
                                        type="number"
                                        step="0.01"
                                        className={styles.checkoutInput}
                                        placeholder={`Mín. $${montoACubrirEfectivo.toFixed(2)}`}
                                        value={billeteRecibido}
                                        onChange={e => setBilleteRecibido(e.target.value)}
                                        style={{ borderColor: '#10b981', padding: '4px 6px', fontSize: '12px' }}
                                    />
                                    <button type="button" onClick={() => setBilleteRecibido(montoACubrirEfectivo.toFixed(2))} style={{ padding: '0 8px', borderRadius: '6px', background: '#10b981', color: 'white', border: 'none', cursor: 'pointer', fontWeight: 'bold', fontSize: '11px' }}>
                                        Exacto
                                    </button>
                                </div>
                            </div>
                            {parseFloat(billeteRecibido) >= montoACubrirEfectivo && (
                                <div style={{ textAlign: 'right' }}>
                                    <div style={{ fontSize: '10px', color: '#047857', fontWeight: 'bold' }}>Cambio:</div>
                                    <div style={{ fontSize: '16px', fontWeight: '900', color: '#047857' }}>${cambioACalcular.toFixed(2)}</div>
                                </div>
                            )}
                        </div>
                    )}

                    <button
                        onClick={handleConfirmarVenta}
                        disabled={carrito.length === 0 || !!bloqueoCajaPendiente}
                        className={styles.btnCheckout}
                        style={{ padding: '10px', fontSize: '14px', marginTop: '2px' }}
                    >
                        <CheckCircle size={18} /> {bloqueoCajaPendiente ? 'Caja Bloqueada' : 'Cobrar'}
                    </button>
                </div>
            </div>

            <ModalDetalleTicket
                isOpen={isTicketModalOpen}
                onClose={() => setIsTicketModalOpen(false)}
                ticket={ticketReciente}
                correoPredefinido={correoTicket}
            />
            <ModalLotes isOpen={isLotesModalOpen} onClose={() => setIsLotesModalOpen(false)} producto={productoLotes} />
            <ModalCierreCaja
                isOpen={isCierreModalOpen}
                datosPendiente={bloqueoCajaPendiente}
                onCierreExitoso={() => {
                    setBloqueoCajaPendiente(null);
                    comprobarCierreAnterior();
                }}
                onClose={() => {
                    setIsCierreModalOpen(false);
                    comprobarCierreAnterior();
                }}
            />
        </div>
    );
};

export default ModuloVentas;