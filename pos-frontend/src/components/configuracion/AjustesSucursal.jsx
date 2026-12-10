import React, { useState, useEffect } from 'react';
import { Store, ShieldCheck, Save, Plus, Trash2, Globe, Check, AlertTriangle, RefreshCw } from 'lucide-react';
import {
    obtenerConfiguracionSucursal,
    actualizarConfiguracionSucursal,
    obtenerRedesPermitidas,
    registrarRedPermitida,
    actualizarRedPermitida,
    eliminarRedPermitida,
    obtenerIpActual
} from '../../services/sucursalService';
import toast from 'react-hot-toast';
import listStyles from '../productos/ListaProductos.module.css';

const AjustesSucursal = () => {
    const [pestaña, setPestaña] = useState('sucursal');
    const [cargando, setCargando] = useState(true);
    const [guardando, setGuardando] = useState(false);

    const [formSucursal, setFormSucursal] = useState({
        nombreComercial: '',
        razonSocial: '',
        rfc: '',
        direccion: '',
        telefono: '',
        correoContacto: '',
        lemaTicket: '',
        pieTicket: '',
        logotipoUrl: '/logo.png'
    });

    const [redes, setRedes] = useState([]);
    const [ipDetectada, setIpDetectada] = useState('');
    const [nuevaRed, setNuevaRed] = useState({ nombreIdentificador: '', direccionIp: '', activo: true });

    useEffect(() => {
        cargarDatos();
    }, []);

    const cargarDatos = async () => {
        setCargando(true);
        try {
            const [conf, listaRedes, miIp] = await Promise.all([
                obtenerConfiguracionSucursal(),
                obtenerRedesPermitidas(),
                obtenerIpActual()
            ]);
            if (conf) setFormSucursal(conf);
            setRedes(listaRedes || []);
            setIpDetectada(miIp?.ipDetectada || '127.0.0.1');
        } catch (error) {
            toast.error("Error al cargar configuración de sucursal.");
        } finally {
            setCargando(false);
        }
    };

    const handleGuardarSucursal = async (e) => {
        e.preventDefault();
        setGuardando(true);
        try {
            await actualizarConfiguracionSucursal(formSucursal);
            toast.success("Parámetros de sucursal y membrete guardados exitosamente.");
        } catch (error) {
            toast.error(error.response?.data || "Error al actualizar la sucursal.");
        } finally {
            setGuardando(false);
        }
    };

    const handleAgregarRed = async (e) => {
        e.preventDefault();
        if (!nuevaRed.nombreIdentificador || !nuevaRed.direccionIp) {
            return toast.error("Complete el identificador y la IP/Rango CIDR.");
        }
        try {
            await registrarRedPermitida(nuevaRed);
            toast.success("Red agregada a la lista blanca.");
            setNuevaRed({ nombreIdentificador: '', direccionIp: '', activo: true });
            const lista = await obtenerRedesPermitidas();
            setRedes(lista);
        } catch (error) {
            toast.error(error.response?.data || "Error al registrar red perimetral.");
        }
    };

    const handleToggleActivo = async (red) => {
        try {
            await actualizarRedPermitida(red.idRed, { ...red, activo: !red.activo });
            const lista = await obtenerRedesPermitidas();
            setRedes(lista);
            toast.success(`Red ${!red.activo ? 'activada' : 'desactivada'}.`);
        } catch (error) {
            toast.error("No se pudo cambiar el estado de la red.");
        }
    };

    const handleEliminarRed = async (idRed) => {
        if (!window.confirm("¿Seguro que deseas remover esta IP de la lista blanca?")) return;
        try {
            await eliminarRedPermitida(idRed);
            toast.success("Red eliminada de la lista blanca.");
            const lista = await obtenerRedesPermitidas();
            setRedes(lista);
        } catch (error) {
            toast.error("Error al eliminar la red.");
        }
    };

    const tabBtn = (activo) => ({
        padding: '10px 20px',
        borderRadius: '8px',
        border: 'none',
        fontWeight: 'bold',
        fontSize: '14px',
        cursor: 'pointer',
        display: 'inline-flex',
        alignItems: 'center',
        gap: '8px',
        backgroundColor: activo ? 'var(--primary-color)' : '#e2e8f0',
        color: activo ? '#ffffff' : '#475569',
        transition: 'all 0.2s'
    });

    if (cargando) {
        return <div className={listStyles.inventoryLayout}><h2 style={{ padding: '30px' }}>Cargando parámetros locales...</h2></div>;
    }

    return (
        <div className={listStyles.inventoryLayout} style={{ overflowY: 'auto' }}>
            <div className={listStyles.invHeader}>
                <div>
                    <h1>Ajustes de sucursal</h1>
                    <p className={listStyles.textLight}>Gestión de datos de membrete fiscal, tickets térmicos y lista blanca de IPs autorizadas</p>
                </div>
            </div>

            <div style={{ display: 'flex', gap: '12px', marginBottom: '20px' }}>
                <button style={tabBtn(pestaña === 'sucursal')} onClick={() => setPestaña('sucursal')}>
                    <Store size={18} /> Datos del Local & Membrete
                </button>
                <button style={tabBtn(pestaña === 'seguridad')} onClick={() => setPestaña('seguridad')}>
                    <ShieldCheck size={18} /> Redes autorizadas
                </button>
            </div>

            {pestaña === 'sucursal' ? (
                <div style={{ background: '#ffffff', padding: '32px', borderRadius: '16px', border: '1px solid #e2e8f0', maxWidth: '850px' }}>
                    <form onSubmit={handleGuardarSucursal} style={{ display: 'flex', flexDirection: 'column', gap: '18px' }}>
                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
                            <div className="input-group">
                                <label>Nombre Comercial *</label>
                                <input
                                    type="text"
                                    required
                                    value={formSucursal.nombreComercial || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, nombreComercial: e.target.value })}
                                />
                            </div>
                            <div className="input-group">
                                <label>Razón Social *</label>
                                <input
                                    type="text"
                                    required
                                    value={formSucursal.razonSocial || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, razonSocial: e.target.value })}
                                />
                            </div>
                        </div>

                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '16px' }}>
                            <div className="input-group">
                                <label>RFC Fiscal *</label>
                                <input
                                    type="text"
                                    required
                                    value={formSucursal.rfc || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, rfc: e.target.value })}
                                />
                            </div>
                            <div className="input-group">
                                <label>Teléfono de Atención *</label>
                                <input
                                    type="text"
                                    required
                                    value={formSucursal.telefono || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, telefono: e.target.value })}
                                />
                            </div>
                            <div className="input-group">
                                <label>Correo Institucional *</label>
                                <input
                                    type="email"
                                    required
                                    value={formSucursal.correoContacto || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, correoContacto: e.target.value })}
                                />
                            </div>
                        </div>

                        <div className="input-group">
                            <label>Dirección Oficial del Local / Sucursal *</label>
                            <input
                                type="text"
                                required
                                value={formSucursal.direccion || ''}
                                onChange={(e) => setFormSucursal({ ...formSucursal, direccion: e.target.value })}
                            />
                        </div>

                        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '16px' }}>
                            <div className="input-group">
                                <label>Lema Impreso en Ticket</label>
                                <input
                                    type="text"
                                    value={formSucursal.lemaTicket || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, lemaTicket: e.target.value })}
                                    placeholder="Ej. Los guardianes de tu salud"
                                />
                            </div>
                            <div className="input-group">
                                <label>Pie de Página del Ticket</label>
                                <input
                                    type="text"
                                    value={formSucursal.pieTicket || ''}
                                    onChange={(e) => setFormSucursal({ ...formSucursal, pieTicket: e.target.value })}
                                    placeholder="Ej. GRACIAS POR SU COMPRA, VUELVA PRONTO"
                                />
                            </div>
                        </div>

                        <div style={{ marginTop: '10px' }}>
                            <button
                                type="submit"
                                disabled={guardando}
                                className={listStyles.btnExport}
                                style={{ backgroundColor: 'var(--primary-color)', color: '#ffffff', borderColor: 'var(--primary-color)', padding: '12px 28px' }}
                            >
                                <Save size={18} /> {guardando ? 'Guardando...' : 'Guardar Parámetros de Sucursal'}
                            </button>
                        </div>
                    </form>
                </div>
            ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '24px', maxWidth: '900px' }}>
                    <div style={{ background: '#ecfdf5', border: '1px solid #a7f3d0', padding: '16px 20px', borderRadius: '12px', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '12px', color: '#065f46' }}>
                            <Globe size={24} />
                            <div>
                                <h4 style={{ margin: 0, fontSize: '14px' }}>IP Pública / Local Actual del Cliente</h4>
                                <p style={{ margin: 0, fontSize: '16px', fontWeight: '800', fontFamily: 'monospace' }}>{ipDetectada}</p>
                            </div>
                        </div>
                        <button
                            type="button"
                            onClick={() => setNuevaRed({ ...nuevaRed, direccionIp: ipDetectada, nombreIdentificador: 'Caja Actual' })}
                            style={{ padding: '8px 14px', borderRadius: '8px', border: '1px solid #059669', background: '#ffffff', color: '#059669', fontWeight: 'bold', cursor: 'pointer', fontSize: '12px' }}
                        >
                            Usar esta IP en formulario
                        </button>
                    </div>

                    <div style={{ background: '#ffffff', padding: '24px', borderRadius: '16px', border: '1px solid #e2e8f0' }}>
                        <h3 style={{ margin: '0 0 16px 0', fontSize: '16px', color: '#0f172a' }}>Agregar Red / Rango a Lista Blanca</h3>
                        <form onSubmit={handleAgregarRed} style={{ display: 'flex', gap: '12px', alignItems: 'flex-end', flexWrap: 'wrap' }}>
                            <div className="input-group" style={{ flex: 1.5, minWidth: '220px' }}>
                                <label>Nombre Identificador</label>
                                <input
                                    type="text"
                                    placeholder="Ej. Caja Principal Mostrador"
                                    value={nuevaRed.nombreIdentificador}
                                    onChange={(e) => setNuevaRed({ ...nuevaRed, nombreIdentificador: e.target.value })}
                                />
                            </div>
                            <div className="input-group" style={{ flex: 1, minWidth: '180px' }}>
                                <label>Dirección IPv4 o CIDR</label>
                                <input
                                    type="text"
                                    placeholder="Ej. 192.168.1.50 o 192.168.1.0/24"
                                    value={nuevaRed.direccionIp}
                                    onChange={(e) => setNuevaRed({ ...nuevaRed, direccionIp: e.target.value })}
                                />
                            </div>
                            <button
                                type="submit"
                                className={listStyles.btnExport}
                                style={{ height: '44px', backgroundColor: 'var(--primary-color)', color: 'white', borderColor: 'var(--primary-color)' }}
                            >
                                <Plus size={18} /> Autorizar IP
                            </button>
                        </form>
                    </div>

                    <div className={listStyles.tableWrapper} style={{ boxShadow: 'none' }}>
                        <div className={listStyles.tableContainer}>
                            <table className={listStyles.modernTable}>
                                <thead>
                                    <tr>
                                        <th>ID</th>
                                        <th>Identificador de Terminal</th>
                                        <th>Dirección IP / CIDR</th>
                                        <th style={{ textAlign: 'center' }}>Estado</th>
                                        <th style={{ textAlign: 'center' }}>Acciones</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    {redes.length === 0 ? (
                                        <tr><td colSpan="5" className={listStyles.emptyTableMsg}>No hay redes registradas. Solo se permitirá el acceso desde este equipo.</td></tr>
                                    ) : redes.map((r) => (
                                        <tr key={r.idRed}>
                                            <td style={{ fontWeight: 'bold' }}>#{r.idRed}</td>
                                            <td><strong>{r.nombreIdentificador}</strong></td>
                                            <td style={{ fontFamily: 'monospace', fontWeight: 'bold', color: '#4f46e5' }}>{r.direccionIp}</td>
                                            <td style={{ textAlign: 'center' }}>
                                                <button
                                                    onClick={() => handleToggleActivo(r)}
                                                    style={{
                                                        padding: '4px 10px',
                                                        borderRadius: '20px',
                                                        border: 'none',
                                                        cursor: 'pointer',
                                                        fontWeight: 'bold',
                                                        fontSize: '11px',
                                                        backgroundColor: r.activo ? '#dcfce7' : '#fee2e2',
                                                        color: r.activo ? '#166534' : '#991b1b'
                                                    }}
                                                >
                                                    {r.activo ? '● Activa' : '○ Inactiva'}
                                                </button>
                                            </td>
                                            <td style={{ textAlign: 'center' }}>
                                                <button
                                                    onClick={() => handleEliminarRed(r.idRed)}
                                                    className={listStyles.actionButtonDanger}
                                                    title="Eliminar de lista blanca"
                                                >
                                                    <Trash2 size={16} />
                                                </button>
                                            </td>
                                        </tr>
                                    ))}
                                </tbody>
                            </table>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default AjustesSucursal;