package com.minisuper.Super.controller;

import java.util.List;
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
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.dto.CompraRequestDTO;
import com.minisuper.Super.model.Compra;
import com.minisuper.Super.repository.CompraRepository;
import com.minisuper.Super.security.Auditable;
import com.minisuper.Super.service.CompraService;
import com.minisuper.Super.service.ExcelService;
import com.minisuper.Super.service.PdfService;

@RestController
@RequestMapping("/api/compras")
@PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
public class CompraController {

    @Autowired
    private PdfService pdfService;

    @Autowired
    private ExcelService excelService;

    @Autowired
    private CompraService compraService;

    @Autowired
    private CompraRepository compraRepository;

    @GetMapping
    public List<Compra> obtenerTodas() {
        return compraRepository.findAll().stream()
                .map(compraService::enriquecerDetallesConLotes)
                .collect(Collectors.toList());
    }

    @Auditable(modulo = "COMPRAS", accion = "REGISTRAR_COMPRA_ABASTO")
    @PostMapping
    public ResponseEntity<?> registrarCompra(@RequestBody CompraRequestDTO request) {
        try {
            Compra compraGenerada = compraService.procesarCompra(request);
            return ResponseEntity.ok(compraGenerada);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al registrar la compra: " + e.getMessage());
        }
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() {
        try {
            List<Compra> compras = compraRepository.findAll().stream()
                    .map(compraService::enriquecerDetallesConLotes)
                    .collect(Collectors.toList());
            byte[] excelBytes = excelService.exportarComprasAExcel(compras);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "Historial_Compras.xlsx");

            return ResponseEntity.ok().headers(headers).body(excelBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> descargarCompraPdf(@PathVariable Integer id) {
        try {
            Compra compra = compraRepository.findById(id).orElseThrow(() -> new Exception("Compra no encontrada"));
            compraService.enriquecerDetallesConLotes(compra);
            byte[] pdfBytes = pdfService.generarCompraPdf(compra);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("inline", "abastecimiento_" + compra.getIdCompra() + ".pdf");
            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}