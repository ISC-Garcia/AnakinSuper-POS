package com.minisuper.Super.controller;

import com.minisuper.Super.dto.GananciaItemDTO;
import com.minisuper.Super.service.ReporteFinancieroService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reportes/ganancias")
@PreAuthorize("hasRole('Gerente')")
public class ReporteFinancieroController {

        @Autowired
        private ReporteFinancieroService reporteFinancieroService;

        @GetMapping
        public ResponseEntity<List<GananciaItemDTO>> obtenerReporte(
                        @RequestParam(required = false) String fechaInicio,
                        @RequestParam(required = false) String fechaFin) {

                LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                                ? LocalDate.parse(fechaInicio.trim())
                                : LocalDate.now();
                LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty()) ? LocalDate.parse(fechaFin.trim())
                                : LocalDate.now();

                return ResponseEntity.ok(reporteFinancieroService.obtenerReporteGanancias(inicio, fin));
        }

        @GetMapping("/excel")
        public ResponseEntity<byte[]> descargarExcel(
                        @RequestParam(required = false) String fechaInicio,
                        @RequestParam(required = false) String fechaFin) {
                try {
                        LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                                        ? LocalDate.parse(fechaInicio.trim())
                                        : LocalDate.now();
                        LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty())
                                        ? LocalDate.parse(fechaFin.trim())
                                        : LocalDate.now();

                        List<GananciaItemDTO> items = reporteFinancieroService.obtenerReporteGanancias(inicio, fin);
                        byte[] bytes = reporteFinancieroService.exportarGananciasAExcel(items, inicio, fin);

                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(
                                        MediaType.parseMediaType(
                                                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
                        headers.setContentDispositionFormData("attachment", "Reporte_Ganancias_Brutas.xlsx");

                        return ResponseEntity.ok().headers(headers).body(bytes);
                } catch (Exception e) {
                        return ResponseEntity.internalServerError().build();
                }
        }

        @GetMapping("/pdf")
        public ResponseEntity<byte[]> descargarPdf(
                        @RequestParam(required = false) String fechaInicio,
                        @RequestParam(required = false) String fechaFin) {
                try {
                        LocalDate inicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                                        ? LocalDate.parse(fechaInicio.trim())
                                        : LocalDate.now();
                        LocalDate fin = (fechaFin != null && !fechaFin.trim().isEmpty())
                                        ? LocalDate.parse(fechaFin.trim())
                                        : LocalDate.now();

                        List<GananciaItemDTO> items = reporteFinancieroService.obtenerReporteGanancias(inicio, fin);
                        byte[] bytes = reporteFinancieroService.exportarGananciasAPdf(items, inicio, fin);

                        HttpHeaders headers = new HttpHeaders();
                        headers.setContentType(MediaType.APPLICATION_PDF);
                        headers.setContentDispositionFormData("attachment", "Reporte_Ganancias_Brutas.pdf");

                        return ResponseEntity.ok().headers(headers).body(bytes);
                } catch (Exception e) {
                        return ResponseEntity.internalServerError().build();
                }
        }
}