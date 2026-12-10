import React, { useState, useEffect } from 'react';
import { useLocation } from 'react-router-dom';
import { PackagePlus, Trash2, CheckCircle, Truck, FileText, Loader2, Sparkles } from 'lucide-react';
import { obtenerProductos } from '../../services/productoService';
import { obtenerProveedores } from '../../services/proveedorService';
import { registrarCompra } from '../../services/compraService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import { useAuthStore } from '../../store/authStore';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import styles from '../ventas/ModuloVentas.module.css';

const ModuloCompras = () => {
    const { usuario } = useAuthStore();
    const location = useLocation();

    const [productos, setProductos] = useState([]);
    const [proveedores, setProveedores] = useState([]);
    const [busqueda, setBusqueda] = useState('');

    const [proveedorSeleccionado, setProveedorSeleccionado] = useState('');
    const [listaCompra, setListaCompra] = useState([]);
    const [notas, setNotas] = useState('');
    const [guardando, setGuardando] = useState(false);

    const hoyIso = obtenerFechaLocal();

    useEffect(() => {
        cargarDatos();
    }, []);

    const cargarDatos = async () => {
        try {
            const [prodsData, provsData] = await Promise.all([
                obtenerProductos(),
                obtenerProveedores()
            ]);
            setProductos(prodsData || []);
            setProveedores(provsData || []);

            // DETECTAR SI LLEGA UNA ORDEN DE COMPRA AUTOMÁTICA DESDE SUGERENCIAS
            if (location.state?.ordenAutomatica) {
                const auto = location.state.ordenAutomatica;
                setProveedorSeleccionado(auto.idProveedor ? auto.idProveedor.toString() : '');
                setListaCompra(auto.items || []);
                setNotas(`Orden generada automáticamente por Asistente de Reabastecimiento para cobertura de ${auto.diasCobertura || 7} días.`);
                toast.success(`¡Surtido cargado automáticamente para ${auto.nombreProveedor || 'Proveedor'}!`, {
                    icon: '🪄',
                    duration: 5000
                });
                window.history.replaceState({}, document.title);
            } else if (provsData && provsData.length > 0) {
                setProveedorSeleccionado(provsData[0].idProveedor.toString());
            }
        } catch (error) {
            console.error("Error al cargar datos:", error);
        }
    };

    const agregarProducto = (producto) => {
        const existe = listaCompra.find(item => item.codigoBarras === producto.codigoBarras);
        if (existe) {
            setListaCompra(listaCompra.map(item =>
                item.codigoBarras === producto.codigoBarras
                    ? { ...item, cantidad: item.cantidad + 1 } : item
            ));
        } else {
            const hoy = new Date();
            hoy.setMonth(hoy.getMonth() + 6);
            const fechaDefault = hoy.toISOString().split('T')[0];

            setListaCompra([...listaCompra, {
                ...producto,
                cantidad: 1,
                precioCompra: producto.costoUltimaCompra ? Number(producto.costoUltimaCompra).toFixed(2) : '',
                fechaCaducidad: fechaDefault
            }]);
        }
    };

    const actualizarItem = (codigoBarras, campo, valor) => {
        setListaCompra(listaCompra.map(item =>
            item.codigoBarras === codigoBarras
                ? { ...item, [campo]: valor } : item
        ));
    };

    const eliminarProducto = (codigoBarras) => {
        setListaCompra(listaCompra.filter(item => item.codigoBarras !== codigoBarras));
    };

    const vaciarLista = () => {
        setListaCompra([]);
        setNotas('');
    };

    const obtenerTotalCompra = () => {
        return listaCompra.reduce((total, item) => {
            const precio = parseFloat(item.precioCompra) || 0;
            const cant = parseInt(item.cantidad) || 0;
            return total + (cant * precio);
        }, 0);
    };

    const handleConfirmarCompra = async () => {
        if (guardando) return;
        if (listaCompra.length === 0) return toast.error("La lista de compra está vacía.");
        if (!proveedorSeleccionado) return toast.error("Debe seleccionar un proveedor.");

        const hayErroresCantidades = listaCompra.some(item => !item.cantidad || parseInt(item.cantidad) <= 0);
        if (hayErroresCantidades) return toast.error("Revise que todas las cantidades sean enteros mayores a 0.");

        const hayErroresPrecios = listaCompra.some(item => {
            const val = parseFloat(item.precioCompra);
            return isNaN(val) || val <= 0;
        });
        if (hayErroresPrecios) return toast.error("Revise que todos los costos unitarios sean mayores a $0.00.");

        const fechaInvalida = listaCompra.some(item => !item.fechaCaducidad || item.fechaCaducidad <= hoyIso);
        if (fechaInvalida) {
            return toast.error("La fecha de caducidad debe ser estrictamente posterior al día de hoy para todos los lotes.");
        }

        setGuardando(true);

        const compraRequest = {
            idEmpleado: usuario?.idEmpleado || 1,
            idProveedor: proveedorSeleccionado,
            notas: notas.trim(),
            items: listaCompra.map(item => ({
                codigoBarras: item.codigoBarras,
                cantidad: parseInt(item.cantidad),
                precioCompra: parseFloat(item.precioCompra),
                fechaCaducidad: item.fechaCaducidad
            }))
        };

        try {
            await registrarCompra(compraRequest);
            toast.success("Compra registrada exitosamente. Lotes e Inventario actualizados.");
            vaciarLista();
            cargarDatos();
        } catch (error) {
            toast.error(error.message || "Error al procesar el ingreso.");
        } finally {
            setGuardando(false);
        }
    };

    const normalizar = (txt) => (txt || '').normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

    const productosFiltrados = productos.filter(p => {
        const termino = normalizar(busqueda);
        return normalizar(p.nombre).includes(termino) ||
            (p.codigoBarras && p.codigoBarras.includes(busqueda.trim())) ||
            (p.subcategoriaMedica && normalizar(p.subcategoriaMedica).includes(termino));
    });

    const opcionesProveedores = proveedores.map(prov => ({
        value: prov.idProveedor.toString(),
        label: `${prov.nombre} ${prov.apellidoPaterno} ${prov.apellidoMaterno || ''}`.trim()
    }));

    return (
        <div className={styles.posLayout}>
            <div className={styles.posCatalog}>
                <div className={styles.catalogHeader}>
                    <h2>Catálogo Maestro</h2>
                    <input
                        type="text"
                        placeholder="Buscar producto a surtir..."
                        className={styles.searchInput}
                        value={busqueda}
                        onChange={(e) => setBusqueda(e.target.value)}
                    />
                </div>

                <div className={styles.productGrid}>
                    {productosFiltrados.map(prod => (
                        <div key={prod.idProducto} className={styles.productCard} onClick={() => agregarProducto(prod)}>
                            <div>
                                <span className={styles.pcCode}>{prod.codigoBarras}</span>
                                <h3 className={styles.pcTitle}>{prod.nombre} {prod.concentracionProducto}</h3>
                            </div>
                            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-end' }}>
                                <span className={styles.pcPrice} style={{ fontSize: '14px', color: 'var(--text-light)' }}>
                                    P. Pub: ${prod.precioInvitado?.toFixed(2)}
                                </span>
                                <span className={prod.stock > 5 ? styles.stockOk : styles.stockLow}>
                                    Stock Actual: {prod.stock}
                                </span>
                            </div>
                        </div>
                    ))}
                </div>
            </div>

            <div className={styles.posCart}>
                <div className={styles.cartHeader} style={{ backgroundColor: 'var(--primary-color)' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                        <PackagePlus size={20} />
                        <h2 style={{ fontSize: '16px', margin: 0 }}>Ingreso de Mercancía</h2>
                    </div>
                    {listaCompra.length > 0 && (
                        <button onClick={vaciarLista} disabled={guardando} style={{ background: 'none', border: 'none', color: '#fca5a5', cursor: 'pointer', fontWeight: 'bold' }}>
                            Vaciar
                        </button>
                    )}
                </div>

                <div className={styles.cartItemsContainer}>
                    {listaCompra.length === 0 ? (
                        <div style={{ textAlign: 'center', color: 'var(--text-light)', marginTop: '50px' }}>
                            <PackagePlus size={48} style={{ margin: '0 auto', opacity: 0.3 }} />
                            <p style={{ marginTop: '10px' }}>Seleccione productos del catálogo o use el Asistente de Reabastecimiento</p>
                        </div>
                    ) : (
                        listaCompra.map(item => {
                            const subtotalItem = (parseFloat(item.precioCompra) || 0) * (parseInt(item.cantidad) || 0);
                            return (
                                <div key={item.codigoBarras} className={styles.cartItem} style={{ flexDirection: 'column', alignItems: 'stretch', gap: '8px' }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                                        <h4 style={{ fontSize: '14px', fontWeight: '600' }}>{item.nombre}</h4>
                                        <button onClick={() => eliminarProducto(item.codigoBarras)} disabled={guardando} style={{ background: 'none', border: 'none', color: 'var(--danger)', cursor: 'pointer' }}>
                                            <Trash2 size={18} />
                                        </button>
                                    </div>
                                    <div style={{ display: 'flex', gap: '12px', alignItems: 'flex-end' }}>
                                        <div style={{ display: 'flex', flexDirection: 'column', width: '65px' }}>
                                            <label style={{ fontSize: '11px', color: 'var(--text-light)' }}>Cant.</label>
                                            <input
                                                type="number" min="1"
                                                className={styles.qtyInput}
                                                style={{ width: '100%' }}
                                                value={item.cantidad}
                                                disabled={guardando}
                                                onChange={(e) => actualizarItem(item.codigoBarras, 'cantidad', parseInt(e.target.value) || 0)}
                                            />
                                        </div>
                                        <div style={{ display: 'flex', flexDirection: 'column', width: '90px' }}>
                                            <label style={{ fontSize: '11px', color: 'var(--text-light)' }}>Costo U. ($)</label>
                                            <input
                                                type="number" step="0.01" min="0.01"
                                                placeholder="0.00"
                                                className={styles.qtyInput}
                                                style={{ width: '100%', borderColor: 'var(--primary-color)' }}
                                                value={item.precioCompra}
                                                disabled={guardando}
                                                onChange={(e) => actualizarItem(item.codigoBarras, 'precioCompra', e.target.value)}
                                            />
                                        </div>
                                        <div style={{ display: 'flex', flexDirection: 'column', flex: 1 }}>
                                            <label style={{ fontSize: '11px', color: 'var(--text-light)' }}>F. Caducidad</label>
                                            <input
                                                type="date"
                                                min={hoyIso}
                                                className={styles.qtyInput}
                                                style={{ width: '100%', padding: '7px' }}
                                                value={item.fechaCaducidad}
                                                disabled={guardando}
                                                onChange={(e) => actualizarItem(item.codigoBarras, 'fechaCaducidad', e.target.value)}
                                            />
                                        </div>
                                        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', width: '70px' }}>
                                            <label style={{ fontSize: '11px', color: 'var(--text-light)' }}>Subtotal</label>
                                            <span style={{ fontWeight: 'bold', color: 'var(--text-dark)' }}>
                                                ${subtotalItem.toFixed(2)}
                                            </span>
                                        </div>
                                    </div>
                                </div>
                            );
                        })
                    )}
                </div>

                <div className={styles.cartTotals}>
                    <div style={{ marginBottom: '14px' }}>
                        <label style={{ fontSize: '13px', fontWeight: '600', color: 'var(--text-main)', display: 'flex', alignItems: 'center', gap: '6px', marginBottom: '6px' }}>
                            <Truck size={16} /> Proveedor:
                        </label>
                        <SelectPremium
                            opciones={opcionesProveedores}
                            value={proveedorSeleccionado}
                            onChange={(e) => setProveedorSeleccionado(e.target.value)}
                            placeholder="Seleccione un proveedor..."
                        />
                    </div>

                    <div style={{ marginBottom: '14px' }}>
                        <label style={{ fontSize: '13px', fontWeight: '600', color: 'var(--text-main)', display: 'flex', alignItems: 'center', gap: '6px', marginBottom: '6px' }}>
                            <FileText size={16} /> Notas / Sugerencias de Pedido:
                        </label>
                        <textarea
                            rows="2"
                            value={notas}
                            onChange={(e) => setNotas(e.target.value)}
                            disabled={guardando}
                            placeholder="Ej. Preguntar por surtido de churritos, confirmar próxima entrega..."
                            style={{ resize: 'none', fontSize: '13px', padding: '8px' }}
                        />
                    </div>

                    <div className={styles.totGrand}>
                        <span className={styles.grandLabel}>Total Inversión</span>
                        <span className={styles.grandAmount}>${obtenerTotalCompra().toFixed(2)}</span>
                    </div>

                    <button
                        onClick={handleConfirmarCompra}
                        disabled={listaCompra.length === 0 || guardando}
                        className={styles.btnCheckout}
                        style={{ backgroundColor: 'var(--primary-color)' }}
                    >
                        {guardando ? (
                            <>
                                <Loader2 size={20} className="animate-spin" /> Procesando Ingreso...
                            </>
                        ) : (
                            <>
                                <CheckCircle size={20} /> Confirmar Ingreso
                            </>
                        )}
                    </button>
                    <p style={{ fontSize: '11px', color: 'var(--text-light)', textAlign: 'center', marginTop: '10px' }}>
                        *Los lotes y costos se actualizarán automáticamente en la base de datos.
                    </p>
                </div>
            </div>
        </div>
    );
};

export default ModuloCompras;