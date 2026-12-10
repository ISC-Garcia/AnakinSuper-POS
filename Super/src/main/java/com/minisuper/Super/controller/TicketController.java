package com.minisuper.Super.controller;

import com.minisuper.Super.model.Ticket;
import com.minisuper.Super.repository.TicketRepository;
import com.minisuper.Super.service.EmailService;
import com.minisuper.Super.service.PdfService;
import com.minisuper.Super.service.ExcelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    @Autowired
    private ExcelService excelService;
    @Autowired
    private PdfService pdfService;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private EmailService emailService;

    @GetMapping
    public List<Ticket> obtenerTodos(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin) {

        if ((fechaInicio != null && !fechaInicio.isEmpty()) || (fechaFin != null && !fechaFin.isEmpty())) {
            LocalDate start = (fechaInicio != null && !fechaInicio.isEmpty())
                    ? LocalDate.parse(fechaInicio)
                    : LocalDate.of(2000, 1, 1);
            LocalDate end = (fechaFin != null && !fechaFin.isEmpty())
                    ? LocalDate.parse(fechaFin)
                    : LocalDate.now();
            return ticketRepository.findByFechaImpresionBetween(start, end);
        }
        return ticketRepository.findAll();
    }

    @PostMapping("/{id}/enviar-correo")
    public ResponseEntity<?> enviarTicketPorCorreo(@PathVariable Integer id, @RequestBody Map<String, String> payload) {
        try {
            String correo = payload.get("correo");
            if (correo == null || correo.trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El correo es obligatorio.");
            }
            Ticket ticket = ticketRepository.findById(id).orElseThrow(() -> new Exception("Ticket no encontrado"));
            byte[] pdfBytes = pdfService.generarTicketPdf(ticket);
            emailService.enviarTicketCorreo(correo, ticket, pdfBytes);
            return ResponseEntity.ok("Correo enviado exitosamente con el PDF adjunto a " + correo);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al enviar correo: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> descargarTicketPdf(@PathVariable Integer id) {
        try {
            Ticket ticket = ticketRepository.findById(id).orElseThrow(() -> new Exception("Ticket no encontrado"));
            byte[] pdfBytes = pdfService.generarTicketPdf(ticket);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("inline", "ticket_" + ticket.getIdTicket() + ".pdf");
            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin) {
        try {
            List<Ticket> tickets;
            if ((fechaInicio != null && !fechaInicio.isEmpty()) || (fechaFin != null && !fechaFin.isEmpty())) {
                LocalDate start = (fechaInicio != null && !fechaInicio.isEmpty())
                        ? LocalDate.parse(fechaInicio)
                        : LocalDate.of(2000, 1, 1);
                LocalDate end = (fechaFin != null && !fechaFin.isEmpty())
                        ? LocalDate.parse(fechaFin)
                        : LocalDate.now();
                tickets = ticketRepository.findByFechaImpresionBetween(start, end);
            } else {
                tickets = ticketRepository.findAll();
            }

            byte[] excelBytes = excelService.exportarTicketsAExcel(tickets);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "Historial_Ventas.xlsx");
            return ResponseEntity.ok().headers(headers).body(excelBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}