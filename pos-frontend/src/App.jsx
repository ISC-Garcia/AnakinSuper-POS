import React, { useState, useEffect } from 'react';
import { Routes, Route, NavLink, Navigate } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';

import ListaProductos from './components/productos/ListaProductos';
import ModuloVentas from './components/ventas/ModuloVentas';
import Login from './components/auth/Login';
import ListaProveedores from './components/proveedores/ListaProveedores';
import ListaEmpleados from './components/empleados/ListaEmpleados';
import Estadisticas from './components/reportes/Estadisticas';
import ReporteGanancias from './components/reportes/ReporteGanancias';
import AuditoriaGeneral from './components/reportes/AuditoriaGeneral';
import ModalCierreCaja from './components/caja/ModalCierreCaja';
import HistorialTickets from './components/ventas/HistorialTickets';
import ModalRetiro from './components/caja/ModalRetiro';
import ModalAutorizacionRfid from './components/caja/ModalAutorizacionRfid';
import HistorialCaja from './components/caja/HistorialCaja';
import NotificacionesStock from './components/ui/NotificacionesStock';
import HistorialCompras from './components/compras/HistorialCompras';
import ListaClientes from './components/clientes/ListaClientes';
import ModuloCompras from './components/compras/ModuloCompras';
import SugerenciasAbasto from './components/compras/SugerenciasAbasto';
import AjustesSucursal from './components/configuracion/AjustesSucursal';
import { useIdleTimer } from './hooks/useIdleTimer';
import ProtectedRoute from './components/auth/ProtectedRoute';
import Ajustes from './components/configuracion/Ajustes';
import AnaliticaAvanzada from './components/reportes/AnaliticaAvanzada';
import { verificarAlertaCajas } from './services/cajaService';


import {
  ShoppingCart,
  ReceiptText,
  PackageSearch,
  PackagePlus,
  Sparkles,
  ClipboardList,
  UserSquare,
  Truck,
  Users,
  Banknote,
  BadgeDollarSign,
  Activity,
  BrainCircuit,
  Building2,
  ShieldAlert,
  Settings,
  LogOut,
  ChevronDown,
  ChevronRight,
  PanelLeftClose,
  PanelLeftOpen,
  AlertOctagon,
  History,
  Store
} from 'lucide-react';

import { useAuthStore } from './store/authStore';
import styles from './App.module.css';

function App() {
  const [isCajaOpen, setIsCajaOpen] = useState(false);
  const [isRetiroOpen, setIsRetiroOpen] = useState(false);
  const [isAuthRfidOpen, setIsAuthRfidOpen] = useState(false);
  const [accionPendienteCaja, setAccionPendienteCaja] = useState(null);
  const [alertaExcesoGlobal, setAlertaExcesoGlobal] = useState(false);

  const [isCollapsed, setIsCollapsed] = useState(false);

  const [seccionesAbiertas, setSeccionesAbiertas] = useState({
    pos: true,
    almacen: true,
    personal: true,
    finanzas: true,
    reportes: true
  });

  const { isAuthenticated, usuario, logout } = useAuthStore();

  useIdleTimer(60);

  useEffect(() => {
    if (isAuthenticated) {
      checarAlertaGlobal();
      const interval = setInterval(checarAlertaGlobal, 60000);
      return () => clearInterval(interval);
    }
  }, [isAuthenticated]);

  const checarAlertaGlobal = async () => {
    const res = await verificarAlertaCajas();
    setAlertaExcesoGlobal(!!res.excesoDetectado);
  };

  if (!isAuthenticated) {
    return (
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  // --- MATRIZ RBAC FRONTEND ---
  const esGerente = usuario?.tipo === 'Gerente';
  const esEncargado = usuario?.tipo === 'Encargado';
  const tienePermisoEspecial = usuario?.permisos === 'S' || usuario?.permisos === 's';

  const esEncargadoS = esEncargado && tienePermisoEspecial;

  // Almacén y Compras: Gerente y ambos Encargados (S y N)
  const puedeAccederAlmacen = esGerente || esEncargado;

  // Personal, Directorios, Finanzas y Reportes: Gerente y Encargado con permisos 'S'
  const puedeSupervisarAvanzado = esGerente || esEncargadoS;

  const toggleSeccion = (seccion) => {
    if (isCollapsed) setIsCollapsed(false);
    setSeccionesAbiertas(prev => ({ ...prev, [seccion]: !prev[seccion] }));
  };

  const navClass = ({ isActive }) => `${styles.navBtn} ${isActive ? styles.navBtnActive : ''}`;

  const handleSolicitarRetiro = () => {
    if (esGerente || esEncargado) {
      setIsRetiroOpen(true);
    } else {
      setAccionPendienteCaja('retiro');
      setIsAuthRfidOpen(true);
    }
  };

  const handleSolicitarCierre = () => {
    if (esGerente || esEncargado) {
      setIsCajaOpen(true);
    } else {
      setAccionPendienteCaja('cierre');
      setIsAuthRfidOpen(true);
    }
  };

  const handleRfidAutorizado = () => {
    if (accionPendienteCaja === 'retiro') {
      setIsRetiroOpen(true);
    } else if (accionPendienteCaja === 'cierre') {
      setIsCajaOpen(true);
    }
    setAccionPendienteCaja(null);
  };

  const nombreCompleto = usuario
    ? `${usuario.nombre || ''} ${usuario.apellidoPaterno || ''} ${usuario.apellidoMaterno || ''}`.trim()
    : '';

  return (
    <div className={styles.appLayout}>
      <Toaster position="top-right" reverseOrder={false} />

      <aside className={`${styles.sidebar} ${isCollapsed ? styles.sidebarCollapsed : ''}`}>
        <div className={styles.sidebarHeader}>
          <div className={styles.brandGroup}>
            {isCollapsed ? (
              <span className={styles.logoFallback} aria-label="AnakinSuper">A</span>
            ) : (
              <img src="/logo.png" alt="AnakinSuper" className={styles.brandWordmark} />
            )}
          </div>

          <button
            type="button"
            onClick={() => setIsCollapsed(!isCollapsed)}
            className={styles.btnCollapse}
            title={isCollapsed ? "Expandir panel" : "Minimizar panel"}
          >
            {isCollapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
          </button>
        </div>

        <nav className={styles.sidebarNav}>
          {/* CATEGORÍA 1: PUNTO DE VENTA (Todos los colaboradores) */}
          <div className={styles.navCategoryGroup}>
            <button
              type="button"
              className={styles.categoryHeader}
              onClick={() => toggleSeccion('pos')}
              title="Punto de Venta"
            >
              <div className={styles.categoryHeaderLeft}>
                <ShoppingCart size={16} color="#818cf8" />
                {!isCollapsed && <span>Punto de Venta</span>}
              </div>
              {!isCollapsed && (seccionesAbiertas.pos ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
            </button>

            {(seccionesAbiertas.pos || isCollapsed) && (
              <div className={styles.categoryContent}>
                <NavLink to="/" end className={navClass} title="Terminal POS">
                  <ShoppingCart size={18} /> {!isCollapsed && <span>Terminal POS</span>}
                </NavLink>
                <NavLink to="/tickets" className={navClass} title="Historial Tickets">
                  <ReceiptText size={18} /> {!isCollapsed && <span>Historial Tickets</span>}
                </NavLink>
              </div>
            )}
          </div>

          {/* CATEGORÍA 2: ALMACÉN Y COMPRAS (Gerente + Encargados S y N) */}
          {puedeAccederAlmacen && (
            <div className={styles.navCategoryGroup}>
              <button
                type="button"
                className={styles.categoryHeader}
                onClick={() => toggleSeccion('almacen')}
                title="Gestión de Almacén y Compras"
              >
                <div className={styles.categoryHeaderLeft}>
                  <PackageSearch size={16} color="#34d399" />
                  {!isCollapsed && <span>Almacén & Compras</span>}
                </div>
                {!isCollapsed && (seccionesAbiertas.almacen ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
              </button>

              {(seccionesAbiertas.almacen || isCollapsed) && (
                <div className={styles.categoryContent}>
                  <NavLink to="/inventario" className={navClass} title="Inventario Maestro">
                    <PackageSearch size={18} /> {!isCollapsed && <span>Inventario Maestro</span>}
                  </NavLink>
                  <NavLink to="/compras" className={navClass} title="Recepción de Abasto">
                    <PackagePlus size={18} /> {!isCollapsed && <span>Recepción de Abasto</span>}
                  </NavLink>
                  <NavLink to="/sugerencias-abasto" className={navClass} title="Asistente de Reorden">
                    <Sparkles size={18} /> {!isCollapsed && <span>Asistente de Reorden</span>}
                  </NavLink>
                  <NavLink to="/historialCompras" className={navClass} title="Historial Compras">
                    <ClipboardList size={18} /> {!isCollapsed && <span>Historial Compras</span>}
                  </NavLink>
                </div>
              )}
            </div>
          )}

          {/* CATEGORÍA 3: PERSONAL Y PROVEEDORES (Gerente + Encargado S) */}
          {puedeSupervisarAvanzado && (
            <div className={styles.navCategoryGroup}>
              <button
                type="button"
                className={styles.categoryHeader}
                onClick={() => toggleSeccion('personal')}
                title="Personal y Proveedores"
              >
                <div className={styles.categoryHeaderLeft}>
                  <Users size={16} color="#fbbf24" />
                  {!isCollapsed && <span>Socios & Personal</span>}
                </div>
                {!isCollapsed && (seccionesAbiertas.personal ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
              </button>

              {(seccionesAbiertas.personal || isCollapsed) && (
                <div className={styles.categoryContent}>
                  <NavLink to="/clientes" className={navClass} title="Clientes & Fidelidad">
                    <UserSquare size={18} /> {!isCollapsed && <span>Clientes & Fidelidad</span>}
                  </NavLink>
                  <NavLink to="/proveedores" className={navClass} title="Proveedores">
                    <Truck size={18} /> {!isCollapsed && <span>Proveedores</span>}
                  </NavLink>
                  <NavLink to="/empleados" className={navClass} title="Gestión de Personal">
                    <Users size={18} /> {!isCollapsed && <span>Gestión de Personal</span>}
                  </NavLink>
                </div>
              )}
            </div>
          )}

          {/* CATEGORÍA 4: FINANZAS Y CAJA (Gerente + Encargado S) */}
          {puedeSupervisarAvanzado && (
            <div className={styles.navCategoryGroup}>
              <button
                type="button"
                className={styles.categoryHeader}
                onClick={() => toggleSeccion('finanzas')}
                title="Finanzas y Caja"
              >
                <div className={styles.categoryHeaderLeft}>
                  <Banknote size={16} color="#60a5fa" />
                  {!isCollapsed && <span>Finanzas & Caja</span>}
                </div>
                {!isCollapsed && (seccionesAbiertas.finanzas ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
              </button>

              {(seccionesAbiertas.finanzas || isCollapsed) && (
                <div className={styles.categoryContent}>
                  <NavLink to="/historialCaja" className={navClass} title="Movimientos de Caja">
                    <History size={18} /> {!isCollapsed && <span>Movimientos de Caja</span>}
                  </NavLink>
                  {esGerente && (
                    <NavLink to="/ganancias" className={navClass} title="Rentabilidad Bruta">
                      <BadgeDollarSign size={18} /> {!isCollapsed && <span>Rentabilidad Bruta</span>}
                    </NavLink>
                  )}
                </div>
              )}
            </div>
          )}

          {/* CATEGORÍA 5: REPORTES Y ANALÍTICA (Gerente + Encargado S) */}
          {puedeSupervisarAvanzado && (
            <div className={styles.navCategoryGroup}>
              <button
                type="button"
                className={styles.categoryHeader}
                onClick={() => toggleSeccion('reportes')}
                title="Reportes y Analítica"
              >
                <div className={styles.categoryHeaderLeft}>
                  <Activity size={16} color="#f472b6" />
                  {!isCollapsed && <span>Analítica & Ajustes</span>}
                </div>
                {!isCollapsed && (seccionesAbiertas.reportes ? <ChevronDown size={14} /> : <ChevronRight size={14} />)}
              </button>

              {(seccionesAbiertas.reportes || isCollapsed) && (
                <div className={styles.categoryContent}>
                  <NavLink to="/estadisticas" className={navClass} title="Métricas Ejecutivas">
                    <Activity size={18} /> {!isCollapsed && <span>Métricas Ejecutivas</span>}
                  </NavLink>
                  <NavLink to="/analitica" className={navClass} title="Inteligencia de Negocio">
                    <BrainCircuit size={18} /> {!isCollapsed && <span>Inteligencia de Negocio</span>}
                  </NavLink>
                  {esGerente && (
                    <>
                      <NavLink to="/sucursal" className={navClass} title="Sucursal & IPs">
                        <Building2 size={18} /> {!isCollapsed && <span>Sucursal & IPs</span>}
                      </NavLink>
                      <NavLink to="/auditoria" className={navClass} title="Bitácora de Auditoría">
                        <ShieldAlert size={18} /> {!isCollapsed && <span>Bitácora de Auditoría</span>}
                      </NavLink>
                    </>
                  )}
                  <NavLink to="/ajustes" className={navClass} title="Ajustes de Hardware">
                    <Settings size={18} /> {!isCollapsed && <span>Ajustes de Hardware</span>}
                  </NavLink>
                </div>
              )}
            </div>
          )}
        </nav>

        {/* ACCIONES DE CAJA Y SESIÓN */}
        <div className={styles.sidebarFooter}>
          <button
            onClick={handleSolicitarRetiro}
            className={styles.navBtn}
            style={{ color: '#34d399' }}
            title="Extraer Efectivo de Caja"
          >
            <Banknote size={18} /> {!isCollapsed && <span>Retirar Dinero</span>}
          </button>
          <button
            onClick={handleSolicitarCierre}
            className={styles.navBtn}
            style={{ color: '#fbbf24' }}
            title="Corte de Caja de Turno"
          >
            <Store size={18} /> {!isCollapsed && <span>Corte de Caja</span>}
          </button>
          <button
            onClick={logout}
            className={styles.navBtn}
            style={{ color: '#f87171' }}
            title="Cerrar Sesión Activa"
          >
            <LogOut size={18} /> {!isCollapsed && <span>Cerrar Sesión</span>}
          </button>
        </div>
      </aside>

      <main className={styles.mainContent}>
        <header className={styles.topBar}>
          {(esGerente || esEncargado) && alertaExcesoGlobal && (
            <div style={{
              display: 'flex',
              alignItems: 'center',
              gap: '8px',
              backgroundColor: '#fee2e2',
              border: '1px solid #f87171',
              padding: '6px 14px',
              borderRadius: '20px',
              color: '#991b1b',
              fontSize: '12px',
              fontWeight: 'bold',
              animation: 'pulse 1.5s infinite'
            }}>
              <AlertOctagon size={16} color="#dc2626" />
              <span>ALERTA: Caja supera $5,000 en efectivo</span>
            </div>
          )}

          {(esGerente || esEncargado) && <NotificacionesStock />}

          <div className={styles.userProfile}>
            <div>
              <p className={styles.userName}>{nombreCompleto}</p>
              <p className={styles.userRole}>
                {usuario.tipo} {usuario.tipo === 'Encargado' ? (tienePermisoEspecial ? '(Nivel S)' : '(Operativo)') : ''}
              </p>
            </div>
            <div className={styles.userAvatar}>
              {usuario.nombre?.charAt(0)}{usuario.apellidoPaterno?.charAt(0)}
            </div>
          </div>
        </header>

        <Routes>
          {/* 1. Terminal POS y Tickets: Todos los roles (Empleado, Encargado N/S, Gerente) */}
          <Route element={<ProtectedRoute rolesPermitidos={['Empleado', 'Encargado', 'Gerente']} />}>
            <Route path="/" element={<ModuloVentas />} />
            <Route path="/tickets" element={<HistorialTickets />} />
          </Route>

          {/* 2. Operación de Almacén: Gerente y Encargados (S y N) */}
          <Route element={<ProtectedRoute rolesPermitidos={['Encargado', 'Gerente']} requierePermisoEspecial={false} />}>
            <Route path="/inventario" element={<ListaProductos />} />
            <Route path="/compras" element={<ModuloCompras />} />
            <Route path="/sugerencias-abasto" element={<SugerenciasAbasto />} />
            <Route path="/historialCompras" element={<HistorialCompras />} />
          </Route>

          {/* 3. Supervisión Administrativa: Gerente y Encargado con Permisos Especiales ('S') */}
          <Route element={<ProtectedRoute rolesPermitidos={['Encargado', 'Gerente']} requierePermisoEspecial={true} />}>
            <Route path="/clientes" element={<ListaClientes />} />
            <Route path="/proveedores" element={<ListaProveedores />} />
            <Route path="/empleados" element={<ListaEmpleados />} />
            <Route path="/historialCaja" element={<HistorialCaja />} />
            <Route path="/estadisticas" element={<Estadisticas />} />
            <Route path="/analitica" element={<AnaliticaAvanzada />} />
            <Route path="/ajustes" element={<Ajustes />} />
          </Route>

          {/* 4. Módulos Exclusivos de Control Máximo: Solo Gerente */}
          <Route element={<ProtectedRoute rolesPermitidos={['Gerente']} />}>
            <Route path="/ganancias" element={<ReporteGanancias />} />
            <Route path="/auditoria" element={<AuditoriaGeneral />} />
            <Route path="/sucursal" element={<AjustesSucursal />} />
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>

      <ModalCierreCaja isOpen={isCajaOpen} onClose={() => setIsCajaOpen(false)} />
      <ModalRetiro isOpen={isRetiroOpen} onClose={() => setIsRetiroOpen(false)} />
      <ModalAutorizacionRfid
        isOpen={isAuthRfidOpen}
        onClose={() => { setIsAuthRfidOpen(false); setAccionPendienteCaja(null); }}
        onAutorizado={handleRfidAutorizado}
        tituloOperacion={accionPendienteCaja === 'retiro' ? "Extracción / Retiro de Dinero" : "Cierre y Corte de Caja"}
      />
    </div>
  );
}

export default App;