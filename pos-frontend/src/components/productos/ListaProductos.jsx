import React, { useState, useEffect, useRef } from 'react';
import { Plus, Edit, Trash2, Search, CalendarClock, FileSpreadsheet, ClipboardCheck, CalendarSearch, RotateCcw } from 'lucide-react';
import axios from 'axios';
import { obtenerProductos, eliminarProducto } from '../../services/productoService';
import ModalProducto from './ModalProducto';
import ModalConfirmacion from '../ui/ModalConfirmacion';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import styles from './ListaProductos.module.css';
import ModalLotes from './ModalLotes';

const ListaProductos = () => {
    const [productos, setProductos] = useState([]);
    const [busqueda, setBusqueda] = useState('');
    const [cargando, setCargando] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [productoAEditar, setProductoAEditar] = useState(null);

    const [caducidadDesde, setCaducidadDesde] = useState('');
    const [caducidadHasta, setCaducidadHasta] = useState('');
    const [categoriaFiltro, setCategoriaFiltro] = useState('');

    const [descargandoPdf, setDescargandoPdf] = useState(false);

    const [isConfirmOpen, setIsConfirmOpen] = useState(false);
    const [idAEliminar, setIdAEliminar] = useState(null);
    const inventorySearchRef = useRef(null);

    const [isLotesModalOpen, setIsLotesModalOpen] = useState(false);
    const [productoLotes, setProductoLotes] = useState(null);

    useEffect(() => {
        cargarDatos();
        if (inventorySearchRef.current) inventorySearchRef.current.focus();
    }, []);

    const abrirLotes = (prod) => {
        setProductoLotes(prod);
        setIsLotesModalOpen(true);
    };

    const cargarDatos = async () => {
        try {
            const data = await obtenerProductos();
            setProductos(data);
        } finally {
            setCargando(false);
        }
    };

    const handleNuevoProducto = () => {
        setProductoAEditar(null);
        setIsModalOpen(true);
    };

    const handleEditar = (prod) => {
        setProductoAEditar(prod);
        setIsModalOpen(true);
    };

    const intentarEliminar = (id) => {
        setIdAEliminar(id);
        setIsConfirmOpen(true);
    };

    const confirmarEliminacion = async () => {
        try {
            await eliminarProducto(idAEliminar);
            toast.success("Producto eliminado correctamente.");
            cargarDatos();
        } catch (error) {
            toast.error("No se puede eliminar porque este producto está en un ticket de venta histórico.");
        }
    };

    const handleScannerBuscador = (e) => {
        e.preventDefault();
        const productoEscaneado = productos.find(p => p.codigoBarras === busqueda.trim());

        if (productoEscaneado) {
            handleEditar(productoEscaneado);
            setBusqueda('');
        }
        if (inventorySearchRef.current) inventorySearchRef.current.focus();
    };

    const limpiarTodosLosFiltros = () => {
        setBusqueda('');
        setCaducidadDesde('');
        setCaducidadHasta('');
        setCategoriaFiltro('');
    };

    const descargarReportePdf = async (incluirStock) => {
        if (descargandoPdf) return;
        setDescargandoPdf(true);
        toast.loading(incluirStock ? "Generando Inventario Valorizado..." : "Generando Hojas de Conteo Ciego...", { id: "pdfInventarioToast" });

        try {
            const params = new URLSearchParams();
            if (caducidadDesde) params.append('fechaInicio', caducidadDesde);
            if (caducidadHasta) params.append('fechaFin', caducidadHasta);
            if (categoriaFiltro) params.append('categoria', categoriaFiltro);
            params.append('incluirStock', incluirStock);

            const response = await axios.get(`/productos/reporte/pdf?${params.toString()}`, {
                responseType: 'blob'
            });

            const nombreArchivo = incluirStock
                ? `Inventario_Valorizado_${new Date().toISOString().split('T')[0]}.pdf`
                : `Hojas_Conteo_Fisico_Ciego_${new Date().toISOString().split('T')[0]}.pdf`;

            const url = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));
            const link = document.createElement('a');
            link.href = url;
            link.setAttribute('download', nombreArchivo);
            document.body.appendChild(link);
            link.click();
            link.parentNode.removeChild(link);
            window.URL.revokeObjectURL(url);

            toast.success("Documento PDF generado exitosamente.", { id: "pdfInventarioToast" });
        } catch (error) {
            toast.error("Error al generar el reporte en PDF.", { id: "pdfInventarioToast" });
        } finally {
            setDescargandoPdf(false);
        }
    };

    const opcionesCategorias = [
        { value: '', label: 'Todas las Categorías' },
        { value: 'Abarrotes', label: 'Abarrotes' },
        { value: 'Farmacia', label: 'Farmacia' },
        { value: 'Panadería', label: 'Panadería' },
        { value: 'Frutas y Verduras', label: 'Frutas y Verduras' },
        { value: 'Carnes y Pescados', label: 'Carnes y Pescados' },
        { value: 'Lácteos y Salchichonería', label: 'Lácteos y Salchichonería' },
        { value: 'Bebidas y Botanas', label: 'Bebidas y Botanas' },
        { value: 'Limpieza y Hogar', label: 'Limpieza y Hogar' },
        { value: 'Mascotas', label: 'Mascotas' },
        { value: 'Ferretería', label: 'Ferretería' },
        { value: 'Ropa y Blancos', label: 'Ropa y Blancos' },
        { value: 'Juguetería y Dulcería', label: 'Juguetería y Dulcería' }
    ];

    const normalizar = (txt) => (txt || '').normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

    const productosFiltrados = productos.filter(p => {
        const termino = normalizar(busqueda);
        const coincideTexto = normalizar(p.nombre).includes(termino) ||
            (p.codigoBarras && p.codigoBarras.includes(busqueda.trim())) ||
            (p.subcategoriaMedica && normalizar(p.subcategoriaMedica).includes(termino));

        const coincideCategoria = !categoriaFiltro || p.categoria === categoriaFiltro;
        return coincideTexto && coincideCategoria;
    });

    const hayFiltrosActivos = busqueda || caducidadDesde || caducidadHasta || categoriaFiltro;

    return (
        <div className={styles.inventoryLayout}>
            <div className={styles.invHeader}>
                <div>
                    <h1>Inventario Maestro</h1>
                    <p className={styles.textLight}>Gestión del catálogo, existencias y auditorías físicas de almacén</p>
                </div>
                <button onClick={handleNuevoProducto} className={styles.btnAdd}>
                    <Plus size={18} strokeWidth={2.5} /> Nuevo Producto
                </button>
            </div>

            <div className={styles.tableWrapper}>
                <div className={`${styles.searchContainer} ${styles.filterContainer}`}>
                    <form onSubmit={handleScannerBuscador} className={styles.searchForm}>
                        <Search size={18} color="var(--text-light)" />
                        <input
                            ref={inventorySearchRef}
                            type="text"
                            placeholder="Buscar por código, nombre o subcategoría médica..."
                            className={styles.searchFormInput}
                            value={busqueda}
                            onChange={(e) => setBusqueda(e.target.value)}
                        />
                        <button type="submit" style={{ display: 'none' }}>Buscar</button>
                    </form>

                    <div style={{ width: '220px' }}>
                        <SelectPremium
                            opciones={opcionesCategorias}
                            value={categoriaFiltro}
                            onChange={(e) => setCategoriaFiltro(e.target.value)}
                            placeholder="Categoría / Dpto."
                        />
                    </div>

                    <div className={styles.dateFilterGroup}>
                        <CalendarSearch size={18} color="var(--text-light)" />
                        <span className={styles.dateLabel}>Cad. Desde:</span>
                        <input
                            type="date"
                            className={styles.dateInput}
                            value={caducidadDesde}
                            onChange={(e) => setCaducidadDesde(e.target.value)}
                        />
                        <span className={styles.dateLabel}>Hasta:</span>
                        <input
                            type="date"
                            className={styles.dateInput}
                            value={caducidadHasta}
                            onChange={(e) => setCaducidadHasta(e.target.value)}
                        />
                    </div>

                    {hayFiltrosActivos && (
                        <button onClick={limpiarTodosLosFiltros} className={styles.btnClearFilters} title="Restablecer todos los filtros">
                            <RotateCcw size={14} style={{ display: 'inline', marginRight: '4px' }} /> Limpiar
                        </button>
                    )}

                    <div style={{ display: 'flex', gap: '8px', marginLeft: 'auto', flexWrap: 'wrap' }}>
                        <button
                            type="button"
                            onClick={() => descargarReportePdf(true)}
                            disabled={descargandoPdf}
                            className={styles.btnExport}
                            title="Descargar PDF con stock del sistema"
                        >
                            <FileSpreadsheet size={16} /> Inventario Valorizado (PDF)
                        </button>
                        <button
                            type="button"
                            onClick={() => descargarReportePdf(false)}
                            disabled={descargandoPdf}
                            className={styles.btnExport}
                            style={{ borderColor: 'var(--primary-color)', color: 'var(--primary-color)' }}
                            title="Descargar hojas de conteo ciego sin stock para auditoría a lápiz"
                        >
                            <ClipboardCheck size={16} /> Hojas de Conteo Físico / Inventario Ciego (PDF)
                        </button>
                    </div>
                </div>

                <div className={styles.tableContainer}>
                    <table className={styles.modernTable}>
                        <thead>
                            <tr>
                                <th>Código</th>
                                <th>Descripción</th>
                                <th>Categoría</th>
                                <th style={{ textAlign: 'right' }}>Precio Pub.</th>
                                <th style={{ textAlign: 'center' }}>Stock Total</th>
                                <th style={{ textAlign: 'center' }}>Acciones</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="6" style={{ textAlign: 'center', padding: '30px' }}>Cargando catálogo...</td></tr>
                            ) : productosFiltrados.length === 0 ? (
                                <tr><td colSpan="6" className={styles.emptyTableMsg}>No se encontraron productos con los criterios seleccionados.</td></tr>
                            ) : productosFiltrados.map((prod) => (
                                <tr key={prod.idProducto}>
                                    <td style={{ fontWeight: '600', color: 'var(--text-light)', fontFamily: 'monospace' }}>{prod.codigoBarras}</td>
                                    <td>
                                        <div className={styles.textDark}>{prod.nombre}</div>
                                        <div className={styles.textLight}>
                                            {prod.concentracionProducto} • {prod.tipoPresentacion}
                                            {prod.subcategoriaMedica && (
                                                <span style={{ marginLeft: '8px', color: '#4f46e5', fontWeight: '700', fontSize: '11px', background: '#e0e7ff', padding: '2px 6px', borderRadius: '8px' }}>
                                                    {prod.subcategoriaMedica}
                                                </span>
                                            )}
                                        </div>
                                    </td>
                                    <td><span className={styles.badge}>{prod.categoria}</span></td>
                                    <td style={{ textAlign: 'right', fontWeight: 'bold' }}>${prod.precioInvitado?.toFixed(2)}</td>
                                    <td style={{ textAlign: 'center' }}>
                                        <span className={prod.stock <= 5 ? styles.danger : styles.success}>
                                            {prod.stock} pz
                                        </span>
                                    </td>
                                    <td>
                                        <div style={{ display: 'flex', gap: '12px', justifyContent: 'center' }}>
                                            <button onClick={() => abrirLotes(prod)} className={styles.actionButtonSecondary} title="Ver Lotes y Caducidades">
                                                <CalendarClock size={18} />
                                            </button>
                                            <button onClick={() => handleEditar(prod)} className={styles.actionButton} title="Editar">
                                                <Edit size={18} />
                                            </button>
                                            <button onClick={() => intentarEliminar(prod.idProducto)} className={styles.actionButtonDanger} title="Eliminar">
                                                <Trash2 size={18} />
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>

            <ModalProducto
                isOpen={isModalOpen}
                onClose={() => { setIsModalOpen(false); if (inventorySearchRef.current) inventorySearchRef.current.focus(); }}
                alGuardar={cargarDatos}
                productoToEdit={productoAEditar}
            />

            <ModalConfirmacion
                isOpen={isConfirmOpen}
                onClose={() => setIsConfirmOpen(false)}
                onConfirm={confirmarEliminacion}
                mensaje="¿Estás seguro de eliminar este producto? Se marcará como inactivo permanentemente del inventario."
            />

            <ModalLotes
                isOpen={isLotesModalOpen}
                onClose={() => setIsLotesModalOpen(false)}
                producto={productoLotes}
                alAjustar={cargarDatos}
            />
        </div>
    );
};

export default ListaProductos;