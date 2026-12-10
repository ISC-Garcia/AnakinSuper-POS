import React, { useState, useEffect, useRef } from 'react';
import { X, Loader2, Pill, Plus } from 'lucide-react';
import axios from 'axios';
import { actualizarProducto } from '../../services/productoService';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import styles from '../ui/ModalForm.module.css';

const ESPECIALIDADES_MEDICAS_CATALOGO = [
    "Analgésico",
    "Antiinflamatorio",
    "Antihistamínico",
    "Antibiótico",
    "Mucolítico",
    "Broncodilatador",
    "Antidiabético",
    "Antiulceroso",
    "Ansiolítico",
    "Antiparasitario",
    "Antihipertensivo",
    "Antitusivo",
    "Diurético",
    "Corticosteroide",
    "Suplemento",
    "Antifúngico",
    "Antidepresivo",
    "Hipolipemiante",
    "Hormona tiroidea",
    "Antiemético",
    "Anticonvulsivo",
    "Anticoagulante",
    "Antipsicótico",
    "Laxante",
    "Dermatológico",
    "Gastrointestinal",
    "Material de Curación"
];

const ModalProducto = ({ isOpen, onClose, alGuardar, productoToEdit }) => {
    const estadoInicial = {
        nombre: '',
        tipoPresentacion: 'Pieza',
        tipoEnvase: 'Empaque',
        categoria: 'Abarrotes',
        codigoBarras: '',
        precioInvitado: '',
        tasaIva: '0.16',
        receta: 'N',
        subcategoriaMedica: ''
    };

    const [formData, setFormData] = useState(estadoInicial);
    const [subcategoriasSeleccionadas, setSubcategoriasSeleccionadas] = useState([]);
    const [busquedaSubcat, setBusquedaSubcat] = useState('');
    const [mostrarDropdownSubcat, setMostrarDropdownSubcat] = useState(false);
    const [concentracionNum, setConcentracionNum] = useState('');
    const [concentracionUnidad, setConcentracionUnidad] = useState('g');
    const [loading, setLoading] = useState(false);
    const subcatWrapperRef = useRef(null);

    useEffect(() => {
        if (productoToEdit) {
            setFormData({
                ...productoToEdit,
                tasaIva: productoToEdit.tasaIva ? String(productoToEdit.tasaIva) : '0.16',
                receta: (productoToEdit.receta ? String(productoToEdit.receta).toUpperCase() : 'N'),
                subcategoriaMedica: productoToEdit.subcategoriaMedica || ''
            });

            if (productoToEdit.subcategoriaMedica && productoToEdit.subcategoriaMedica.trim()) {
                const arr = productoToEdit.subcategoriaMedica.split(',').map(s => s.trim()).filter(Boolean);
                setSubcategoriasSeleccionadas(arr);
            } else {
                setSubcategoriasSeleccionadas([]);
            }

            if (productoToEdit.concentracionProducto) {
                const partes = productoToEdit.concentracionProducto.split(' ');
                setConcentracionNum(partes[0] || '');
                setConcentracionUnidad(partes[1] || 'g');
            } else {
                setConcentracionNum('');
                setConcentracionUnidad('g');
            }
        } else {
            setFormData(estadoInicial);
            setSubcategoriasSeleccionadas([]);
            setConcentracionNum('');
            setConcentracionUnidad('g');
        }
        setBusquedaSubcat('');
        setMostrarDropdownSubcat(false);
        setLoading(false);
    }, [productoToEdit, isOpen]);

    useEffect(() => {
        const handleClickOutside = (e) => {
            if (subcatWrapperRef.current && !subcatWrapperRef.current.contains(e.target)) {
                setMostrarDropdownSubcat(false);
            }
        };
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    if (!isOpen) return null;

    const handleCategoriaChange = (nuevaCategoria) => {
        const categoriasTasaCero = ['Farmacia', 'Frutas y Verduras', 'Carnes y Pescados', 'Panadería'];
        const tasaSugerida = categoriasTasaCero.includes(nuevaCategoria) ? '0.00' : '0.16';

        setFormData(prev => ({
            ...prev,
            categoria: nuevaCategoria,
            tasaIva: tasaSugerida,
            receta: nuevaCategoria === 'Farmacia' ? prev.receta : 'N',
            subcategoriaMedica: nuevaCategoria === 'Farmacia' ? prev.subcategoriaMedica : ''
        }));
    };

    const handleChange = (e) => {
        const { name, value } = e.target;
        setFormData({ ...formData, [name]: value });
    };

    const handleConcentracionNumChange = (e) => {
        const value = e.target.value.replace(/[^0-9.]/g, '');
        if ((value.match(/\./g) || []).length > 1) return;
        setConcentracionNum(value);
    };

    const toggleSubcategoria = (subcat) => {
        if (subcategoriasSeleccionadas.includes(subcat)) {
            setSubcategoriasSeleccionadas(subcategoriasSeleccionadas.filter(s => s !== subcat));
        } else {
            setSubcategoriasSeleccionadas([...subcategoriasSeleccionadas, subcat]);
        }
        setBusquedaSubcat('');
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (loading) return;

        const nombreLimpio = formData.nombre ? formData.nombre.trim() : '';
        const codigoLimpio = formData.codigoBarras ? formData.codigoBarras.trim() : '';
        const precioNum = parseFloat(formData.precioInvitado);

        if (!codigoLimpio) {
            return toast.error("El código de barras no puede estar vacío ni contener solo espacios.");
        }
        if (!nombreLimpio) {
            return toast.error("El nombre del producto no puede estar vacío ni contener solo espacios.");
        }
        if (isNaN(precioNum) || precioNum <= 0) {
            return toast.error("El precio debe ser un número válido mayor a 0.");
        }

        setLoading(true);

        try {
            const concentracionFinal = concentracionNum.trim() ? `${concentracionNum.trim()} ${concentracionUnidad}` : '';
            const flagReceta = formData.categoria === 'Farmacia' ? formData.receta : 'N';
            const subcategoriasTexto = formData.categoria === 'Farmacia'
                ? subcategoriasSeleccionadas.join(', ')
                : null;

            const productoFormateado = {
                ...formData,
                nombre: nombreLimpio,
                codigoBarras: codigoLimpio,
                concentracionProducto: concentracionFinal,
                unidadesPorEnvase: 1,
                receta: flagReceta,
                subcategoriaMedica: subcategoriasTexto,
                tasaIva: parseFloat(formData.tasaIva),
                precioInvitado: precioNum,
                precioEmpleado: (precioNum * 0.95).toFixed(2),
                stock: productoToEdit ? productoToEdit.stock : 0
            };

            if (productoToEdit) {
                await actualizarProducto(productoToEdit.idProducto, productoFormateado);
                toast.success("Producto actualizado exitosamente");
            } else {
                await axios.post('/productos', productoFormateado);
                toast.success("Producto registrado (Stock Inicial: 0). Use Compras para abastecer.");
            }
            alGuardar();
            onClose();
        } catch (error) {
            const mensajeError = error.response?.data || "Error al guardar el producto.";
            toast.error(typeof mensajeError === 'string' ? mensajeError : "Error al guardar el producto.");
        } finally {
            setLoading(false);
        }
    };

    const departamentosMinisuper = [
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

    const opcionesPresentacion = [
        { value: 'Pieza', label: 'Pieza' },
        { value: 'Empaque', label: 'Empaque' },
        { value: 'Botella', label: 'Botella' },
        { value: 'Lata', label: 'Lata' },
        { value: 'Bolsa', label: 'Bolsa' },
        { value: 'Caja', label: 'Caja' },
        { value: 'Kilo', label: 'Kilo' },
        { value: 'Litro', label: 'Litro' },
        { value: 'Tableta', label: 'Tableta' },
        { value: 'Frasco', label: 'Frasco' }
    ];

    const opcionesUnidad = [
        { value: 'mg', label: 'mg' },
        { value: 'g', label: 'g' },
        { value: 'kg', label: 'kg' },
        { value: 'ml', label: 'ml' },
        { value: 'L', label: 'L' },
        { value: 'pz', label: 'pz' },
        { value: 'paquete', label: 'paquete' },
        { value: 'oz', label: 'oz' },
        { value: 'galón', label: 'galón' },
        { value: 'docena', label: 'docena' },
        { value: 'lata', label: 'lata' },
        { value: 'sobre', label: 'sobre' }
    ];

    const opcionesImpuesto = [
        { value: '0.00', label: 'Exento / Tasa 0% (Farmacia, Frutas/Verduras, Carnes, Panadería)' },
        { value: '0.16', label: 'Tasa 16% (Abarrotes, Bebidas, Limpieza, etc.)' }
    ];

    const normalizar = (txt) => (txt || '').normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();

    const sugerenciasFiltradas = ESPECIALIDADES_MEDICAS_CATALOGO.filter(item =>
        normalizar(item).includes(normalizar(busquedaSubcat)) && !subcategoriasSeleccionadas.includes(item)
    );

    return (
        <div className={styles.modalOverlay}>
            <div className={`${styles.modalContainer} ${styles.maxWidth2xl}`}>
                <div className={styles.modalHeader}>
                    <h2 className={styles.modalTitle}>{productoToEdit ? 'Editar Producto' : 'Registrar Nuevo Producto'}</h2>
                    <button onClick={onClose} disabled={loading} className={styles.btnClose}>
                        <X size={24} />
                    </button>
                </div>

                <form onSubmit={handleSubmit} className={styles.modalBody}>
                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Código de Barras *</label>
                            <input
                                required
                                type="text"
                                name="codigoBarras"
                                value={formData.codigoBarras}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="Escanee o teclee el código"
                            />
                        </div>
                        <div className="input-group">
                            <label>Nombre del Producto *</label>
                            <input
                                required
                                type="text"
                                name="nombre"
                                value={formData.nombre}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="Ej. Paracetamol 500mg"
                            />
                        </div>
                    </div>

                    <div className={styles.grid3}>
                        <div className="input-group">
                            <label>Contenido Neto / Porción</label>
                            <div style={{ display: 'flex', gap: '8px' }}>
                                <input
                                    type="text"
                                    placeholder="Ej. 500"
                                    value={concentracionNum}
                                    onChange={handleConcentracionNumChange}
                                    disabled={loading}
                                    style={{ width: '55%' }}
                                />
                                <div style={{ width: '45%' }}>
                                    <SelectPremium
                                        opciones={opcionesUnidad}
                                        value={concentracionUnidad}
                                        onChange={(e) => setConcentracionUnidad(e.target.value)}
                                    />
                                </div>
                            </div>
                        </div>
                        <div className="input-group">
                            <label>Presentación</label>
                            <SelectPremium
                                opciones={opcionesPresentacion}
                                value={formData.tipoPresentacion}
                                onChange={(e) => handleChange({ target: { name: 'tipoPresentacion', value: e.target.value } })}
                            />
                        </div>
                        <div className="input-group">
                            <label>Departamento Principal *</label>
                            <SelectPremium
                                opciones={departamentosMinisuper}
                                value={formData.categoria}
                                onChange={(e) => handleCategoriaChange(e.target.value)}
                            />
                        </div>
                    </div>

                    {formData.categoria === 'Farmacia' && (
                        <div style={{ background: '#f8fafc', padding: '16px', borderRadius: '12px', border: '1px solid #cbd5e1', display: 'flex', flexDirection: 'column', gap: '14px' }}>
                            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <Pill size={18} color="#4f46e5" />
                                    <label style={{ fontSize: '13px', fontWeight: 'bold', color: '#0f172a' }}>
                                        Especialidades y subcategorías médicas
                                    </label>
                                </div>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <input
                                        type="checkbox"
                                        id="chkReceta"
                                        checked={formData.receta === 'S'}
                                        onChange={(e) => {
                                            const v = e.target.checked ? 'S' : 'N';
                                            setFormData({ ...formData, receta: v });
                                        }}
                                        style={{ width: '16px', height: '16px', cursor: 'pointer' }}
                                    />
                                    <label htmlFor="chkReceta" style={{ fontSize: '12px', fontWeight: 'bold', color: '#991b1b', cursor: 'pointer' }}>
                                        Requiere receta médica
                                    </label>
                                </div>
                            </div>

                            <div ref={subcatWrapperRef} style={{ position: 'relative' }}>
                                <div style={{
                                    minHeight: '44px',
                                    border: '1px solid #cbd5e1',
                                    borderRadius: '8px',
                                    padding: '6px 10px',
                                    backgroundColor: '#ffffff',
                                    display: 'flex',
                                    flexWrap: 'wrap',
                                    gap: '6px',
                                    alignItems: 'center'
                                }}>
                                    {subcategoriasSeleccionadas.map(subcat => (
                                        <span
                                            key={subcat}
                                            style={{
                                                backgroundColor: '#e0e7ff',
                                                color: '#3730a3',
                                                fontSize: '12px',
                                                fontWeight: 'bold',
                                                padding: '4px 10px',
                                                borderRadius: '16px',
                                                display: 'inline-flex',
                                                alignItems: 'center',
                                                gap: '6px'
                                            }}
                                        >
                                            {subcat}
                                            <button
                                                type="button"
                                                onClick={() => toggleSubcategoria(subcat)}
                                                style={{ background: 'none', border: 'none', color: '#4338ca', cursor: 'pointer', padding: 0, display: 'flex', fontSize: '12px', fontWeight: '900' }}
                                            >
                                                ✕
                                            </button>
                                        </span>
                                    ))}

                                    <input
                                        type="text"
                                        placeholder={subcategoriasSeleccionadas.length === 0 ? "Escriba para buscar y añadir subcategorías médicas..." : "Buscar otra..."}
                                        value={busquedaSubcat}
                                        onChange={(e) => {
                                            setBusquedaSubcat(e.target.value);
                                            setMostrarDropdownSubcat(true);
                                        }}
                                        onFocus={() => setMostrarDropdownSubcat(true)}
                                        style={{ border: 'none', outline: 'none', background: 'transparent', flex: 1, minWidth: '180px', padding: '4px' }}
                                    />
                                </div>

                                {mostrarDropdownSubcat && sugerenciasFiltradas.length > 0 && (
                                    <div style={{
                                        position: 'absolute',
                                        top: 'calc(100% + 4px)',
                                        left: 0,
                                        right: 0,
                                        backgroundColor: '#ffffff',
                                        border: '1px solid #cbd5e1',
                                        borderRadius: '8px',
                                        boxShadow: '0 10px 15px -3px rgba(0,0,0,0.15)',
                                        zIndex: 100,
                                        maxHeight: '200px',
                                        overflowY: 'auto'
                                    }}>
                                        {sugerenciasFiltradas.map(sug => (
                                            <div
                                                key={sug}
                                                onClick={() => toggleSubcategoria(sug)}
                                                style={{
                                                    padding: '10px 14px',
                                                    fontSize: '13px',
                                                    fontWeight: '600',
                                                    cursor: 'pointer',
                                                    borderBottom: '1px solid #f1f5f9',
                                                    display: 'flex',
                                                    justifyContent: 'space-between',
                                                    alignItems: 'center',
                                                    color: '#1e293b'
                                                }}
                                                onMouseEnter={(e) => e.currentTarget.style.backgroundColor = '#f8fafc'}
                                                onMouseLeave={(e) => e.currentTarget.style.backgroundColor = '#ffffff'}
                                            >
                                                <span>{sug}</span>
                                                <Plus size={15} color="#4f46e5" />
                                            </div>
                                        ))}
                                    </div>
                                )}
                            </div>
                        </div>
                    )}

                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Impuesto Aplicable (IVA) *</label>
                            <SelectPremium
                                opciones={opcionesImpuesto}
                                value={formData.tasaIva}
                                onChange={(e) => handleChange({ target: { name: 'tasaIva', value: e.target.value } })}
                            />
                        </div>

                        <div className="input-group">
                            <label>Precio Público Sugerido ($) *</label>
                            <input
                                required
                                type="number"
                                step="0.01"
                                min="0.01"
                                name="precioInvitado"
                                value={formData.precioInvitado}
                                onChange={handleChange}
                                disabled={loading}
                                placeholder="0.00"
                            />
                        </div>
                    </div>

                    <div className={styles.grid2}>
                        <div className="input-group">
                            <label>Stock Global Actual</label>
                            <input
                                type="text"
                                value={productoToEdit ? `${productoToEdit.stock} pz` : '0 pz (Nuevo)'}
                                disabled
                                style={{ backgroundColor: '#f1f5f9', color: '#94a3b8', fontWeight: 'bold', cursor: 'not-allowed', border: '1px solid #e2e8f0' }}
                            />
                        </div>

                        <div className="input-group" style={{ display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                            <div style={{ width: '100%', padding: '10px', background: '#e0e7ff', border: '1px dashed #6366f1', borderRadius: '8px', fontSize: '11px', color: '#4338ca', lineHeight: 1.4 }}>
                                <strong>Departamento & Subcategorías:</strong> Los departamentos estructuran la tienda general, y las subcategorías catalogan la función farmacológica.
                            </div>
                        </div>
                    </div>

                    <div className={styles.footerActions}>
                        <button type="button" onClick={onClose} disabled={loading} className={styles.btnCancel}>
                            Cancelar
                        </button>
                        <button type="submit" disabled={loading} className={styles.btnSubmit}>
                            {loading ? (
                                <span style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
                                    <Loader2 size={16} className="animate-spin" /> Guardando...
                                </span>
                            ) : (
                                productoToEdit ? 'Guardar Cambios' : 'Registrar Producto'
                            )}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );
};

export default ModalProducto;