package com.minisuper.Super.security;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.minisuper.Super.dto.CompraRequestDTO;
import com.minisuper.Super.dto.OperacionCajaDTO;
import com.minisuper.Super.model.BitacoraAuditoria;
import com.minisuper.Super.model.Compra;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.Lote;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.repository.BitacoraAuditoriaRepository;
import com.minisuper.Super.repository.EmpleadoRepository;

import jakarta.servlet.http.HttpServletRequest;

@Aspect
@Component
public class AuditoriaAspect {

    @Autowired
    private BitacoraAuditoriaRepository bitacoraRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @AfterReturning(value = "@annotation(auditable)", returning = "resultado")
    public void registrarAuditoria(JoinPoint joinPoint, Auditable auditable, Object resultado) {
        try {
            Integer idEmpleado = 1;
            String nombreEmpleado = "Sistema / Administrador";
            String rol = "Gerente";

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getName() != null && !auth.getName().equals("anonymousUser")) {
                try {
                    idEmpleado = Integer.parseInt(auth.getName());
                    Empleado emp = empleadoRepository.findById(idEmpleado).orElse(null);
                    if (emp != null) {
                        String mat = (emp.getApellidoMaterno() != null && !emp.getApellidoMaterno().trim().isEmpty())
                                ? " " + emp.getApellidoMaterno().trim()
                                : "";
                        nombreEmpleado = (emp.getNombre() + " " + emp.getApellidoPaterno() + mat).trim();
                        rol = emp.getTipo();
                    }
                } catch (NumberFormatException ignored) {
                }
            }

            String ip = "127.0.0.1";
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String xForwardedFor = request.getHeader("X-Forwarded-For");
                if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
                    ip = xForwardedFor.split(",")[0].trim();
                } else {
                    ip = request.getRemoteAddr();
                }
            }

            if (ip != null) {
                ip = ip.trim();
                if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
                    ip = "127.0.0.1";
                }
            } else {
                ip = "127.0.0.1";
            }

            String detallesFinales = formatearDetalleHumano(auditable.accion(), joinPoint.getArgs(), resultado);

            if (detallesFinales.length() > 1950) {
                detallesFinales = detallesFinales.substring(0, 1950) + "...";
            }

            BitacoraAuditoria bitacora = new BitacoraAuditoria();
            bitacora.setIdEmpleado(idEmpleado);
            bitacora.setNombreEmpleado(nombreEmpleado);
            bitacora.setRol(rol);
            bitacora.setModulo(auditable.modulo());
            bitacora.setAccion(auditable.accion());
            bitacora.setDetalles(detallesFinales);
            bitacora.setFechaHora(LocalDateTime.now());
            bitacora.setDireccionIp(ip);

            bitacoraRepository.save(bitacora);

        } catch (Exception e) {
            System.err.println("Error al persistir evento en bitácora de auditoría: " + e.getMessage());
        }
    }

    private String formatearDetalleHumano(String accion, Object[] args, Object resultado) {
        try {
            switch (accion) {
                case "CREAR_PRODUCTO": {
                    Producto p = null;
                    if (args != null && args.length > 0 && args[0] instanceof Producto prodArg) {
                        p = prodArg;
                    } else if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof Producto prodRes) {
                        p = prodRes;
                    }
                    if (p != null) {
                        String precioStr = p.getPrecioInvitado() != null
                                ? String.format(Locale.US, "%.2f", p.getPrecioInvitado())
                                : "0.00";
                        return String.format("Dio de alta el producto '%s' con código '%s' y precio $%s",
                                p.getNombre() != null ? p.getNombre() : "Sin nombre",
                                p.getCodigoBarras() != null ? p.getCodigoBarras() : "S/C",
                                precioStr);
                    }
                    return "Dio de alta un nuevo producto en el catálogo.";
                }

                case "MODIFICAR_PRECIO_PRODUCTO": {
                    Integer id = (args != null && args.length > 0 && args[0] instanceof Integer idProd) ? idProd : null;
                    BigDecimal precio = null;
                    if (args != null && args.length > 1 && args[1] instanceof Producto pArg) {
                        precio = pArg.getPrecioInvitado();
                    } else if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof Producto pRes) {
                        if (id == null)
                            id = pRes.getIdProducto();
                        precio = pRes.getPrecioInvitado();
                    }
                    String precioStr = precio != null ? String.format(Locale.US, "%.2f", precio) : "0.00";
                    return String.format("Actualizó datos/precio del producto ID #%s a $%s",
                            id != null ? id.toString() : "?", precioStr);
                }

                case "RETIRO_CAJA": {
                    BigDecimal monto = BigDecimal.ZERO;
                    String operacion = "Retiro";
                    if (args != null && args.length > 0 && args[0] instanceof OperacionCajaDTO dto) {
                        if (dto.getCantidad() != null)
                            monto = dto.getCantidad();
                        if (dto.getNombreOperacion() != null)
                            operacion = dto.getNombreOperacion();
                    }
                    return String.format(Locale.US, "Realizó un retiro de efectivo por $%.2f motivo: %s", monto,
                            operacion);
                }

                case "REGISTRAR_COMPRA_ABASTO": {
                    Integer idCompra = null;
                    int cantProductos = 0;
                    String nombreProveedor = "Proveedor General";

                    if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof Compra compra) {
                        idCompra = compra.getIdCompra();
                        if (compra.getDetalles() != null) {
                            cantProductos = compra.getDetalles().size();
                        }
                        if (compra.getProveedor() != null) {
                            String mat = (compra.getProveedor().getApellidoMaterno() != null
                                    && !compra.getProveedor().getApellidoMaterno().trim().isEmpty())
                                            ? " " + compra.getProveedor().getApellidoMaterno().trim()
                                            : "";
                            nombreProveedor = (compra.getProveedor().getNombre() + " "
                                    + compra.getProveedor().getApellidoPaterno() + mat).trim();
                        }
                    } else if (args != null && args.length > 0 && args[0] instanceof CompraRequestDTO reqDto) {
                        if (reqDto.getItems() != null)
                            cantProductos = reqDto.getItems().size();
                    }

                    return String.format("Ingresó compra #%s con %d productos del proveedor %s",
                            idCompra != null ? idCompra.toString() : "?", cantProductos, nombreProveedor);
                }

                case "AJUSTE_MERMA": {
                    Object idLote = (args != null && args.length > 0) ? args[0] : "?";
                    Object cant = "?";
                    Object motivo = "No especificado";
                    if (args != null && args.length > 1 && args[1] instanceof Map<?, ?> map) {
                        if (map.containsKey("cantidadReducir"))
                            cant = map.get("cantidadReducir");
                        if (map.containsKey("motivo"))
                            motivo = map.get("motivo");
                    }

                    String infoProd = "";
                    if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof Lote l) {
                        if (l.getProducto() != null) {
                            infoProd = " (Producto: " + l.getProducto().getNombre() + " | Cód: "
                                    + l.getProducto().getCodigoBarras() + ")";
                        }
                    }

                    return String.format("Dio de baja %s pz del lote #%s%s por motivo: '%s'", cant, idLote, infoProd,
                            motivo);
                }

                case "ELIMINAR_PRODUCTO": {
                    Object id = (args != null && args.length > 0) ? args[0] : "?";
                    return String.format("Eliminó del catálogo maestro el producto ID #%s", id);
                }

                case "CREAR_EMPLEADO": {
                    if (resultado instanceof ResponseEntity<?> re && re.getBody() instanceof Empleado emp) {
                        return String.format("Registró al colaborador '%s %s' con ID #%d y puesto '%s'",
                                emp.getNombre(), emp.getApellidoPaterno(), emp.getIdEmpleado(), emp.getTipo());
                    }
                    return "Registró a un nuevo colaborador en el sistema.";
                }

                case "ACTUALIZAR_EMPLEADO": {
                    Object id = (args != null && args.length > 0) ? args[0] : "?";
                    return String.format("Actualizó el expediente del colaborador ID #%s", id);
                }

                case "RESET_PASSWORD_EMPLEADO": {
                    Object id = (args != null && args.length > 0) ? args[0] : "?";
                    return String.format(
                            "Restableció la contraseña del empleado #%s", id);
                }

                case "ELIMINAR_EMPLEADO": {
                    Object id = (args != null && args.length > 0) ? args[0] : "?";
                    return String.format("Dio de baja del sistema al colaborador ID #%s", id);
                }

                case "AUTORIZACION_RFID_CAJA":
                    return "Validó exitosamente una autorización de caja mediante tarjeta física RFID.";

                case "GENERAR_PDF_INVENTARIO":
                    return "Generó y descargó el reporte de auditoría física de inventario en PDF.";

                default:
                    return "Operación ejecutada con éxito.";
            }
        } catch (Exception ex) {
            return "Operación ejecutada con éxito.";
        }
    }
}