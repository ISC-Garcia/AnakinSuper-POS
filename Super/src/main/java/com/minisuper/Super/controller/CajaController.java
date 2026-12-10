package com.minisuper.Super.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.dto.OperacionCajaDTO;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.OperacionCaja;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.OperacionCajaRepository;
import com.minisuper.Super.repository.TicketRepository;
import com.minisuper.Super.security.Auditable;
import com.minisuper.Super.service.PdfService;

@RestController
@RequestMapping("/api/caja")
public class CajaController {

    @Autowired
    private OperacionCajaRepository operacionCajaRepository;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private EmpleadoRepository empleadoRepository;
    @Autowired
    private PdfService pdfService;

    @GetMapping("/verificar-cierre-pendiente/{idEmpleado}")
    public ResponseEntity<?> verificarCierrePendiente(@PathVariable Integer idEmpleado) {
        try {
            List<LocalDate> fechasConVenta = ticketRepository.findFechasAnterioresConVentasEfectivo(idEmpleado);
            for (LocalDate fechaVenta : fechasConVenta) {
                Long cierres = operacionCajaRepository.countCierresPorEmpleadoYFecha(idEmpleado, fechaVenta);
                if (cierres == 0) {
                    BigDecimal efectivo = ticketRepository.sumVentasEfectivoPorEmpleadoYFecha(idEmpleado, fechaVenta);
                    Map<String, Object> resp = new HashMap<>();
                    resp.put("bloqueado", true);
                    resp.put("fechaPendiente", fechaVenta.toString());
                    resp.put("montoPendiente", efectivo);
                    resp.put("mensaje", "OPERACIÓN DENEGADA: Tiene un corte de caja pendiente de la jornada del "
                            + fechaVenta + ". Debe regularizar el corte antes de operar hoy.");
                    return ResponseEntity.ok(resp);
                }
            }
            return ResponseEntity.ok(Map.of("bloqueado", false));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al verificar turno pendiente: " + e.getMessage());
        }
    }

    @GetMapping("/saldo/{idEmpleado}")
    public ResponseEntity<?> obtenerSaldoCaja(@PathVariable Integer idEmpleado) {
        try {
            BigDecimal ventasEfectivo = ticketRepository.sumVentasEfectivoPorEmpleadoYDia(idEmpleado);
            BigDecimal retirosYcortes = operacionCajaRepository.sumRetirosPorEmpleadoYDia(idEmpleado);
            BigDecimal saldoNeto = ventasEfectivo.subtract(retirosYcortes);

            if (saldoNeto.compareTo(BigDecimal.ZERO) < 0) {
                saldoNeto = BigDecimal.ZERO;
            }
            return ResponseEntity.ok(saldoNeto);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al consultar el saldo: " + e.getMessage());
        }
    }

    @Auditable(modulo = "CAJA", accion = "RETIRO_CAJA")
    @PostMapping("/operacion")
    public ResponseEntity<?> registrarOperacion(@RequestBody OperacionCajaDTO request) {
        try {
            Empleado empleado = empleadoRepository.findById(request.getIdEmpleado())
                    .orElseThrow(() -> new Exception("Empleado no encontrado"));

            LocalDate fechaOperacion = request.getFecha() != null ? request.getFecha() : LocalDate.now();

            BigDecimal ventasEfectivo = ticketRepository.sumVentasEfectivoPorEmpleadoYFecha(request.getIdEmpleado(),
                    fechaOperacion);
            BigDecimal retirosYcortes = operacionCajaRepository.sumRetirosPorEmpleadoYFecha(request.getIdEmpleado(),
                    fechaOperacion);
            BigDecimal saldoAnterior = ventasEfectivo.subtract(retirosYcortes);
            if (saldoAnterior.compareTo(BigDecimal.ZERO) < 0) {
                saldoAnterior = BigDecimal.ZERO;
            }

            OperacionCaja operacion = new OperacionCaja();
            operacion.setNombreOperacion(request.getNombreOperacion());
            operacion.setCantidad(request.getCantidad());
            operacion.setFecha(fechaOperacion);
            operacion.setHora(LocalTime.now());
            operacion.setEmpleado(empleado);

            OperacionCaja guardada = operacionCajaRepository.save(operacion);

            BigDecimal saldoNuevo = saldoAnterior.subtract(request.getCantidad()).setScale(2, RoundingMode.DOWN);
            if (saldoNuevo.compareTo(BigDecimal.ZERO) < 0) {
                saldoNuevo = BigDecimal.ZERO.setScale(2, RoundingMode.DOWN);
            }

            byte[] pdfBytes = pdfService.generarTicketCajaPdf(guardada, saldoAnterior, saldoNuevo);
            String base64Pdf = Base64.getEncoder().encodeToString(pdfBytes);

            Map<String, Object> response = new HashMap<>();
            response.put("mensaje", "Operación registrada exitosamente.");
            response.put("pdfBase64", base64Pdf);
            response.put("idOperacionCaja", guardada.getIdOperacionCaja());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al registrar operación: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    @GetMapping("/historial")
    public ResponseEntity<?> obtenerHistorial(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin,
            @RequestParam(required = false) String busqueda) {
        try {
            LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                    ? LocalDate.parse(fechaInicio.trim())
                    : LocalDate.now();
            LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty())
                    ? LocalDate.parse(fechaFin.trim())
                    : LocalDate.now();

            List<OperacionCaja> operaciones = operacionCajaRepository.findByFechaBetween(inicio, fin);

            if (busqueda != null && !busqueda.trim().isEmpty()) {
                String term = busqueda.trim().toLowerCase();
                operaciones = operaciones.stream().filter(op -> {
                    String empNombre = op.getEmpleado() != null
                            ? (op.getEmpleado().getNombre() + " " + op.getEmpleado().getApellidoPaterno()).toLowerCase()
                            : "";
                    String empId = op.getEmpleado() != null ? String.valueOf(op.getEmpleado().getIdEmpleado()) : "";
                    String folio = String.valueOf(op.getIdOperacionCaja());
                    String operacion = op.getNombreOperacion() != null ? op.getNombreOperacion().toLowerCase() : "";

                    return empNombre.contains(term) || empId.contains(term) || folio.contains(term)
                            || operacion.contains(term);
                }).collect(Collectors.toList());
            }

            return ResponseEntity.ok(operaciones);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al consultar el historial de caja: " + e.getMessage());
        }
    }

    @Auditable(modulo = "CAJA", accion = "AUTORIZACION_RFID_CAJA")
    @PostMapping("/autorizar-rfid")
    public ResponseEntity<?> autorizarPorRfid(@RequestBody Map<String, String> payload) {
        try {
            String uidTarjeta = payload.get("uidTarjeta");
            if (uidTarjeta == null || uidTarjeta.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("Debe presentar una tarjeta física RFID.");
            }

            String hashRfid = encriptarRFID(uidTarjeta.trim());
            Empleado empleado = empleadoRepository.findByUidTarjeta(hashRfid)
                    .or(() -> empleadoRepository.findByUidTarjeta(uidTarjeta.trim()))
                    .orElse(null);

            if (empleado == null) {
                return ResponseEntity.status(401).body("Tarjeta RFID no reconocida en el sistema.");
            }

            if (empleado.getActivo() != null && empleado.getActivo().equals("0")) {
                return ResponseEntity.status(403).body("El usuario asignado a la tarjeta se encuentra inactivo.");
            }

            boolean esAutorizado = "Gerente".equalsIgnoreCase(empleado.getTipo()) ||
                    "Encargado".equalsIgnoreCase(empleado.getTipo()) ||
                    (empleado.getPermisos() != null && empleado.getPermisos() == 'S');

            if (!esAutorizado) {
                return ResponseEntity.status(403).body("Acceso denegado: Se requiere tarjeta de Encargado o Gerente.");
            }

            Map<String, Object> resp = new HashMap<>();
            resp.put("autorizado", true);
            resp.put("idAutorizador", empleado.getIdEmpleado());
            resp.put("nombreAutorizador", empleado.getNombre() + " " + empleado.getApellidoPaterno());
            resp.put("rol", empleado.getTipo());

            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error durante la autorización RFID: " + e.getMessage());
        }
    }

    @GetMapping("/operacion/{id}/pdf")
    public ResponseEntity<byte[]> reimprimirOperacionPdf(@PathVariable Integer id) {
        try {
            OperacionCaja op = operacionCajaRepository.findById(id)
                    .orElseThrow(() -> new Exception("Operación de caja no encontrada"));

            BigDecimal saldoAnterior = BigDecimal.ZERO;
            BigDecimal saldoNuevo = BigDecimal.ZERO;
            if (op.getEmpleado() != null) {
                BigDecimal ventas = ticketRepository
                        .sumVentasEfectivoPorEmpleadoYFecha(op.getEmpleado().getIdEmpleado(), op.getFecha());
                BigDecimal retiros = operacionCajaRepository
                        .sumRetirosPorEmpleadoYFecha(op.getEmpleado().getIdEmpleado(), op.getFecha());
                saldoAnterior = ventas.subtract(retiros).add(op.getCantidad());
                saldoNuevo = saldoAnterior.subtract(op.getCantidad());
                if (saldoAnterior.compareTo(BigDecimal.ZERO) < 0)
                    saldoAnterior = BigDecimal.ZERO;
                if (saldoNuevo.compareTo(BigDecimal.ZERO) < 0)
                    saldoNuevo = BigDecimal.ZERO;
            }

            byte[] pdfBytes = pdfService.generarTicketCajaPdf(op, saldoAnterior, saldoNuevo);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("inline", "comprobante_caja_" + op.getIdOperacionCaja() + ".pdf");

            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/alerta-limite")
    public ResponseEntity<?> verificarAlertaLimiteEfectivo() {
        try {
            List<Empleado> activos = empleadoRepository.findByEliminadoFalse();
            boolean hayExceso = false;
            BigDecimal limite = new BigDecimal("5000");

            for (Empleado emp : activos) {
                if ("1".equals(emp.getActivo())) {
                    BigDecimal ventas = ticketRepository.sumVentasEfectivoPorEmpleadoYDia(emp.getIdEmpleado());
                    BigDecimal retiros = operacionCajaRepository.sumRetirosPorEmpleadoYDia(emp.getIdEmpleado());
                    BigDecimal saldo = ventas.subtract(retiros);
                    if (saldo.compareTo(limite) >= 0) {
                        hayExceso = true;
                        break;
                    }
                }
            }

            Map<String, Object> resp = new HashMap<>();
            resp.put("excesoDetectado", hayExceso);
            resp.put("limiteSeguridad", limite);

            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("excesoDetectado", false));
        }
    }

    private String encriptarRFID(String rfidPlano) {
        if (rfidPlano == null || rfidPlano.isEmpty())
            return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rfidPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return rfidPlano;
        }
    }
}