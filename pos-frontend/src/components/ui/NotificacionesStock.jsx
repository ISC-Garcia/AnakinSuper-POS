import React, { useState, useEffect, useRef } from 'react';
import { Bell, AlertTriangle, Clock } from 'lucide-react';
import { obtenerProductosBajoStock, obtenerProductosProximosACaducar } from '../../services/productoService';
import styles from './NotificacionesStock.module.css';

const NotificacionesStock = () => {
    const [productosBajoStock, setProductosBajoStock] = useState([]);
    const [productosPorCaducar, setProductosPorCaducar] = useState([]);
    const [isOpen, setIsOpen] = useState(false);
    const dropdownRef = useRef(null);

    useEffect(() => {
        cargarAlertas();
        const interval = setInterval(() => cargarAlertas(), 300000);
        const handleClickOutside = (event) => {
            if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
                setIsOpen(false);
            }
        };
        document.addEventListener("mousedown", handleClickOutside);

        return () => {
            clearInterval(interval);
            document.removeEventListener("mousedown", handleClickOutside);
        };
    }, []);

    const cargarAlertas = async () => {
        try {
            const [bajoStock, porCaducar] = await Promise.all([
                obtenerProductosBajoStock(),
                obtenerProductosProximosACaducar()
            ]);
            setProductosBajoStock(bajoStock || []);
            setProductosPorCaducar(porCaducar || []);
        } catch (error) {
            console.error("Error al cargar alertas integrales", error);
        }
    };

    const totalAlertas = productosBajoStock.length + productosPorCaducar.length;
    if (totalAlertas === 0) return null;

    return (
        <div className={styles.wrapper} ref={dropdownRef}>
            <button onClick={() => setIsOpen(!isOpen)} className={styles.triggerBtn}>
                <Bell size={24} />
                <span className={styles.badge}>{totalAlertas}</span>
            </button>

            {isOpen && (
                <div className={styles.dropdown}>
                    {/* STOCK CRÍTICO */}
                    {productosBajoStock.length > 0 && (
                        <>
                            <div className={styles.headerDanger}>
                                <AlertTriangle size={16} />
                                <h3 className={styles.headerTitle}>Stock Crítico ({productosBajoStock.length})</h3>
                            </div>
                            <div className={styles.list}>
                                {productosBajoStock.map(p => (
                                    <div key={`stock-${p.idProducto}`} className={styles.listItem}>
                                        <div className={styles.itemInfo}>
                                            <span className={styles.itemName}>{p.nombre}</span>
                                            <span className={styles.itemCode}>{p.codigoBarras}</span>
                                        </div>
                                        <span className={styles.pillDanger}>Quedan: {p.stock}</span>
                                    </div>
                                ))}
                            </div>
                        </>
                    )}

                    {/* CADUCIDAD */}
                    {productosPorCaducar.length > 0 && (
                        <>
                            <div className={styles.headerWarning}>
                                <Clock size={16} />
                                <h3 className={styles.headerTitle}>Próximos a Caducar ({productosPorCaducar.length})</h3>
                            </div>
                            <div className={styles.list}>
                                {productosPorCaducar.map(p => (
                                    <div key={`cad-${p.idProducto}`} className={styles.listItem}>
                                        <div className={styles.itemInfo}>
                                            <span className={styles.itemName}>{p.nombre}</span>
                                            <span className={styles.itemDate}>Vence: {p.fechaCaducidad}</span>
                                        </div>
                                        <span className={styles.pillWarning}>Lote: {p.stock} pz</span>
                                    </div>
                                ))}
                            </div>
                        </>
                    )}
                </div>
            )}
        </div>
    );
};

export default NotificacionesStock;