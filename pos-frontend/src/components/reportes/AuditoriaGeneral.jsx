import React, { useState, useEffect } from 'react';
import { ShieldAlert, CalendarSearch, Download, Search, RotateCcw, Eye } from 'lucide-react';
import { obtenerBitacoraAuditoria, exportarBitacoraExcel } from '../../services/auditoriaService';
import { obtenerEmpleados } from '../../services/empleadoService';
import { obtenerFechaLocal } from '../../utils/dateUtils';
import { useAuthStore } from '../../store/authStore';
import SelectPremium from '../ui/SelectPremium';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';

const AuditoriaGeneral = () => {
    const hoy = obtenerFechaLocal();
    const { usuario } = useAuthStore();

    const [logs, setLogs] = useState([]);
    const [empleados, setEmpleados] = useState([]);
    const [cargando, setCargando] = useState(true);

    const [fechaInicio, setFechaInicio] = useState(hoy);
    const [fechaFin, setFechaFin] = useState(hoy);
    const [moduloFiltro, setModuloFiltro] = useState('');
    const [accionFiltro, setAccionFiltro] = useState('');
    const [idEmpleadoFiltro, setIdEmpleadoFiltro] = useState('');
    const [busqueda, setBusqueda] = useState('');

    const [modalDetalle, setModalDetalle] = useState(null);

    const esAutorizado = usuario?.tipo === 'Gerente' || usuario?.permisos === 'S' || usuario?.permisos === 's';

    useEffect(() => {
        if (esAutorizado) {
            cargarCatalogos();
            cargarLogs();
        }
    }, [fechaInicio, fechaFin, moduloFiltro, accionFiltro, idEmpleadoFiltro]);

    const cargarCatalogos = async () => {
        try {
            const emps = await obtenerEmpleados();
            setEmpleados(emps || []);
        } catch (e) {
            console.error("Error cargando empleados en auditoría", e);
        }
    };

    const cargarLogs = async () => {
        setCargando(true);
        try {
            const data = await obtenerBitacoraAuditoria({
                fechaInicio,
                fechaFin,
                modulo: moduloFiltro,
                accion: accionFiltro,
                idEmpleado: idEmpleadoFiltro,
                busqueda
            });
            setLogs(data || []);
        } catch (error) {
            toast.error("Error al consultar el registro de auditoría.");
        } finally {
            setCargando(false);
        }
    };

    const handleBuscar = (e) => {
        e.preventDefault();
        cargarLogs();
    };

    const handleLimpiarFiltros = () => {
        setFechaInicio(hoy);
        setFechaFin(hoy);
        setModuloFiltro('');
        setAccionFiltro('');
        setIdEmpleadoFiltro('');
        setBusqueda('');
    };

    const handleExportarExcel = async () => {
        toast.loading("Exportando bitácora de auditoría...", { id: "excelAudit" });
        try {
            const blob = await exportarBitacoraExcel({
                fechaInicio,
                fechaFin,
                modulo: moduloFiltro,
                accion: accionFiltro,
                idEmpleado: idEmpleadoFiltro,
                busqueda
            });
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = `Bitacora_Auditoria_${fechaInicio}_al_${fechaFin}.xlsx`;
            document.body.appendChild(a);
            a.click();
            a.parentNode.removeChild(a);
            window.URL.revokeObjectURL(url);
            toast.success("Bitácora exportada correctamente.", { id: "excelAudit" });
        } catch (e) {
            toast.error("Error al exportar archivo Excel.", { id: "excelAudit" });
        }
    };

    const obtenerNombreCompletoEmpleado = (idEmp, nombreLog) => {
        const emp = empleados.find(e => e.idEmpleado === idEmp);
        if (emp) {
            const mat = emp.apellidoMaterno ? ` ${emp.apellidoMaterno}` : '';
            return `${emp.nombre} ${emp.apellidoPaterno}${mat}`.trim();
        }
        return nombreLog || 'Colaborador';
    };

    if (!esAutorizado) {
        return (
            <div className={listStyles.inventoryLayout} style={{ alignItems: 'center', justifyContent: 'center', textAlign: 'center' }}>
                <ShieldAlert size={64} color="var(--danger)" style={{ marginBottom: '16px' }} />
                <h2 style={{ color: '#0f172a', fontWeight: '800' }}>Acceso Restringido a Gerencia</h2>
                <p style={{ color: '#64748b', maxWidth: '450px', marginTop: '8px' }}>
                    Esta consola de auditoría contiene registros clasificados y solo es accesible para la Dirección General o personal con permisos nivel 'S'.
                </p>
            </div>
        );
    }

    const opcionesModulos = [
        { value: '', label: 'Todos los Módulos' },
        { value: 'PRODUCTOS', label: 'PRODUCTOS' },
        { value: 'INVENTARIO', label: 'INVENTARIO' },
        { value: 'CAJA', label: 'CAJA' },
        { value: 'COMPRAS', label: 'COMPRAS' },
        { value: 'EMPLEADOS', label: 'EMPLEADOS' },
        { value: 'REPORTES', label: 'REPORTES' }
    ];

    const opcionesAcciones = [
        { value: '', label: 'Todas las Acciones' },
        { value: 'CREAR_PRODUCTO', label: 'CREAR_PRODUCTO' },
        { value: 'MODIFICAR_PRECIO_PRODUCTO', label: 'MODIFICAR_PRECIO_PRODUCTO' },
        { value: 'ELIMINAR_PRODUCTO', label: 'ELIMINAR_PRODUCTO' },
        { value: 'AJUSTE_MERMA', label: 'AJUSTE_MERMA' },
        { value: 'RETIRO_CAJA', label: 'RETIRO_CAJA' },
        { value: 'AUTORIZACION_RFID_CAJA', label: 'AUTORIZACION_RFID_CAJA' },
        { value: 'REGISTRAR_COMPRA_ABASTO', label: 'REGISTRAR_COMPRA_ABASTO' },
        { value: 'CREAR_EMPLEADO', label: 'CREAR_EMPLEADO' },
        { value: 'ACTUALIZAR_EMPLEADO', label: 'ACTUALIZAR_EMPLEADO' },
        { value: 'ELIMINAR_EMPLEADO', label: 'ELIMINAR_EMPLEADO' },
        { value: 'GENERAR_PDF_INVENTARIO', label: 'GENERAR_PDF_INVENTARIO' }
    ];

    const opcionesEmpleados = [
        { value: '', label: 'Todos los Colaboradores' },
        ...empleados.map(e => ({
            value: String(e.idEmpleado),
            label: `[ID: ${e.idEmpleado}] ${e.nombre} ${e.apellidoPaterno} ${e.apellidoMaterno || ''}`.trim()
        }))
    ];

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1 style={{ display: 'flex', alignItems: 'center', gap: '10px' }}>
                        <ShieldAlert size={28} color="var(--primary-color)" /> Bitácora de Auditoría Global (Activity Log)
                    </h1>
                    <p className={listStyles.textLight}>Trazabilidad rigurosa e inmutable de operaciones sensibles ejecutadas en el sistema</p>
                </div>
            </div>

            <div className={listStyles.searchContainer} style={{ marginBottom: '16px', borderRadius: '12px' }}>
                <form onSubmit={handleBuscar} className={listStyles.searchFlex} style={{ maxWidth: '280px' }}>
                    <div className={listStyles.searchForm} style={{ width: '100%' }}>
                        <Search size={18} color="var(--text-light)" />
                        <input
                            type="text"
                            placeholder="Buscar en detalles, IP o colaborador..."
                            className={listStyles.searchFormInput}
                            value={busqueda}
                            onChange={(e) => setBusqueda(e.target.value)}
                        />
                    </div>
                </form>

                <div style={{ width: '180px' }}>
                    <SelectPremium
                        opciones={opcionesModulos}
                        value={moduloFiltro}
                        onChange={(e) => setModuloFiltro(e.target.value)}
                        placeholder="Módulo"
                    />
                </div>

                <div style={{ width: '220px' }}>
                    <SelectPremium
                        opciones={opcionesAcciones}
                        value={accionFiltro}
                        onChange={(e) => setAccionFiltro(e.target.value)}
                        placeholder="Acción Específica"
                    />
                </div>

                <div style={{ width: '220px' }}>
                    <SelectPremium
                        opciones={opcionesEmpleados}
                        value={idEmpleadoFiltro}
                        onChange={(e) => setIdEmpleadoFiltro(e.target.value)}
                        placeholder="Colaborador"
                    />
                </div>

                <div className={listStyles.dateFilterGroup}>
                    <CalendarSearch size={18} color="var(--text-light)" />
                    <span className={listStyles.dateLabel}>Desde:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaInicio} onChange={(e) => setFechaInicio(e.target.value)} />
                    <span className={listStyles.dateLabel}>Hasta:</span>
                    <input type="date" className={listStyles.dateInput} value={fechaFin} onChange={(e) => setFechaFin(e.target.value)} />
                </div>

                <button onClick={handleLimpiarFiltros} className={listStyles.btnClearFilters}>
                    <RotateCcw size={14} style={{ display: 'inline', marginRight: '4px' }} /> Hoy / Limpiar
                </button>

                <button onClick={handleExportarExcel} className={listStyles.btnExport} style={{ marginLeft: 'auto' }}>
                    <Download size={16} /> Exportar Excel
                </button>
            </div>

            <div className={listStyles.tableWrapper}>
                <div className={listStyles.tableContainer}>
                    <table className={listStyles.modernTable}>
                        <thead>
                            <tr>
                                <th>ID</th>
                                <th>Fecha y Hora</th>
                                <th>Colaborador</th>
                                <th>Rol</th>
                                <th>Módulo</th>
                                <th>Acción</th>
                                <th>Detalles del Evento</th>
                                <th>IP Origen</th>
                                <th style={{ textAlign: 'center' }}>Ver</th>
                            </tr>
                        </thead>
                        <tbody>
                            {cargando ? (
                                <tr><td colSpan="9" className={listStyles.emptyTableMsg}>Inspeccionando registros de auditoría...</td></tr>
                            ) : logs.length === 0 ? (
                                <tr><td colSpan="9" className={listStyles.emptyTableMsg}>No se encontraron eventos registrados para el filtro solicitado.</td></tr>
                            ) : logs.map((log) => {
                                const nombreComp = obtenerNombreCompletoEmpleado(log.idEmpleado, log.nombreEmpleado);
                                return (
                                    <tr key={log.idAuditoria}>
                                        <td style={{ fontWeight: '700', color: 'var(--primary-color)', fontFamily: 'monospace' }}>
                                            #{log.idAuditoria}
                                        </td>
                                        <td style={{ fontSize: '12px', whiteSpace: 'nowrap' }}>{log.fechaHora}</td>
                                        <td>
                                            <div style={{ fontWeight: '700', color: '#0f172a' }}>{nombreComp}</div>
                                            <div style={{ fontSize: '11px', color: '#64748b' }}>ID: {log.idEmpleado}</div>
                                        </td>
                                        <td>
                                            <span className={listStyles.badge} style={{ backgroundColor: log.rol === 'Gerente' ? '#fef08a' : '#e0e7ff', color: log.rol === 'Gerente' ? '#854d0e' : '#4338ca' }}>
                                                {log.rol}
                                            </span>
                                        </td>
                                        <td>
                                            <span className={listStyles.badge} style={{ borderColor: '#cbd5e1' }}>
                                                {log.modulo}
                                            </span>
                                        </td>
                                        <td>
                                            <span style={{
                                                display: 'inline-block',
                                                padding: '4px 8px',
                                                borderRadius: '6px',
                                                fontSize: '11px',
                                                fontWeight: '800',
                                                fontFamily: 'monospace',
                                                backgroundColor: log.accion.includes('ELIMINAR') ? '#fee2e2' : (log.accion.includes('CREAR') ? '#dcfce7' : '#f1f5f9'),
                                                color: log.accion.includes('ELIMINAR') ? '#991b1b' : (log.accion.includes('CREAR') ? '#166534' : '#334155')
                                            }}>
                                                {log.accion}
                                            </span>
                                        </td>
                                        <td style={{ maxWidth: '340px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap', fontSize: '12px', color: '#475569' }}>
                                            {log.detalles}
                                        </td>
                                        <td style={{ fontFamily: 'monospace', fontSize: '11px', color: '#64748b' }}>
                                            {log.direccionIp}
                                        </td>
                                        <td style={{ textAlign: 'center' }}>
                                            <button
                                                onClick={() => setModalDetalle(log)}
                                                className={listStyles.actionButtonSecondary}
                                                title="Ver detalles completos"
                                            >
                                                <Eye size={16} />
                                            </button>
                                        </td>
                                    </tr>
                                );
                            })}
                        </tbody>
                    </table>
                </div>
            </div>

            {modalDetalle && (
                <div style={{
                    position: 'fixed', top: 0, left: 0, right: 0, bottom: 0,
                    backgroundColor: 'rgba(15, 23, 42, 0.75)',
                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                    zIndex: 9999, padding: '20px'
                }}>
                    <div style={{
                        background: '#ffffff', borderRadius: '16px', maxWidth: '600px', width: '100%',
                        padding: '24px', boxShadow: '0 25px 50px -12px rgba(0,0,0,0.25)', border: '1px solid #e2e8f0'
                    }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #e2e8f0', paddingBottom: '12px', marginBottom: '16px' }}>
                            <h3 style={{ margin: 0, color: '#0f172a', fontSize: '18px', fontWeight: '800' }}>
                                Registro de Auditoría #{modalDetalle.idAuditoria}
                            </h3>
                            <button onClick={() => setModalDetalle(null)} style={{ background: 'none', border: 'none', cursor: 'pointer', fontSize: '18px', color: '#64748b' }}>✕</button>
                        </div>
                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px', fontSize: '13px', marginBottom: '16px' }}>
                            <div><strong>Fecha y Hora:</strong> <p style={{ margin: '4px 0', color: '#475569' }}>{modalDetalle.fechaHora}</p></div>
                            <div><strong>IP Cliente:</strong> <p style={{ margin: '4px 0', color: '#475569', fontFamily: 'monospace' }}>{modalDetalle.direccionIp}</p></div>
                            <div>
                                <strong>Colaborador:</strong>
                                <p style={{ margin: '4px 0', color: '#475569' }}>
                                    [ID: {modalDetalle.idEmpleado}] {obtenerNombreCompletoEmpleado(modalDetalle.idEmpleado, modalDetalle.nombreEmpleado)}
                                </p>
                            </div>
                            <div><strong>Rol:</strong> <p style={{ margin: '4px 0', color: '#475569' }}>{modalDetalle.rol}</p></div>
                            <div><strong>Módulo:</strong> <p style={{ margin: '4px 0', color: '#475569' }}>{modalDetalle.modulo}</p></div>
                            <div><strong>Acción:</strong> <p style={{ margin: '4px 0', color: '#475569', fontWeight: 'bold' }}>{modalDetalle.accion}</p></div>
                        </div>
                        <div style={{ marginTop: '12px' }}>
                            <strong>Detalles de la Operación (Lenguaje Natural):</strong>
                            <div style={{ background: '#f8fafc', padding: '14px', borderRadius: '8px', border: '1px solid #cbd5e1', fontSize: '13px', color: '#1e293b', lineHeight: 1.5, marginTop: '6px' }}>
                                {modalDetalle.detalles}
                            </div>
                        </div>
                        <div style={{ textAlign: 'right', marginTop: '20px' }}>
                            <button onClick={() => setModalDetalle(null)} className={listStyles.btnExport} style={{ backgroundColor: '#0f172a', color: 'white', borderColor: '#0f172a' }}>
                                Cerrar Ventana
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default AuditoriaGeneral;