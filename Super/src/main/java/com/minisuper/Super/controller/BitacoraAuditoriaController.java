package com.minisuper.Super.controller;

import com.minisuper.Super.model.BitacoraAuditoria;
import com.minisuper.Super.service.BitacoraService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
@PreAuthorize("hasRole('Gerente')")
public class BitacoraAuditoriaController {

        @Autowired
        private BitacoraService bitacoraService;

        @GetMapping
        public ResponseEntity<?> consultarLogs(
                        @RequestParam(required = false) String fechaInicio,
                        @RequestParam(required = false) String fechaFin,
                        @RequestParam(required = false) String modulo,
                        @RequestParam(required = false) String accion,
                        @RequestParam(required = false) Integer idEmpleado,
                        @RequestParam(required = false) String busqueda) {

                LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                                ? LocalDate.parse(fechaInicio.trim())
                                : LocalDate.now();
                LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty())
                                ? LocalDate.parse(fechaFin.trim())
                                : LocalDate.now();

                List<BitacoraAuditoria> logs = bitacoraService.consultarLogs(inicio, fin, modulo, accion, idEmpleado,
                                busqueda);
                return ResponseEntity.ok(logs);
        }

        @GetMapping("/exportar/excel")
        public ResponseEntity<?> exportarExcel(
                        @RequestParam(required = false) String fechaInicio,
                        @RequestParam(required = false) String fechaFin,
                        @RequestParam(required = false) String modulo,
                        @RequestParam(required = false) String accion,
                        @RequestParam(required = false) Integer idEmpleado,
                        @RequestParam(required = false) String busqueda) {

                try {
                        LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                                        ? LocalDate.parse(fechaInicio.trim())
                                        : LocalDate.now();
                        LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty())
                                        ? LocalDate.parse(fechaFin.trim())
                                        : LocalDate.now();

                        List<BitacoraAuditoria> logs = bitacoraService.consultarLogs(inicio, fin, modulo, accion,
                                        idEmpleado, busqueda);
                        byte[] excelBytes = bitacoraService.exportarLogsAExcel(logs);

                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(
                                        MediaType.parseMediaType(
                                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
                        headers.setContentDispositionFormData("attachment", "Bitacora_Auditoria_Global.xlsx");

                        return ResponseEntity.ok().headers(headers).body(excelBytes);
                } catch (Exception e) {
                        return ResponseEntity.internalServerError().build();
                }
        }
}