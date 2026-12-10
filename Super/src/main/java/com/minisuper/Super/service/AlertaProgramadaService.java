package com.minisuper.Super.service;

import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.ProductoRepository;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AlertaProgramadaService {
    @Value("${spring.mail.username}")
    private String remitente;


    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private JavaMailSender mailSender;

    @Scheduled(cron = "0 0 8,20 * * ?")
    public void ejecutarRevisionYNotificacionAutomatica() {
        try {
            List<Producto> bajoStock = productoRepository.findByStockLessThanEqual(5);
            List<Producto> porCaducar = productoRepository.findProductosProximosACaducar(LocalDate.now().plusDays(15));

            if (bajoStock.isEmpty() && porCaducar.isEmpty()) {
                return;
            }

            List<Empleado> lideres = empleadoRepository.findByEliminadoFalse().stream()
                    .filter(e -> "1".equals(e.getActivo())
                            && ("Gerente".equalsIgnoreCase(e.getTipo()) || "Encargado".equalsIgnoreCase(e.getTipo())))
                    .filter(e -> e.getCorreo() != null && !e.getCorreo().trim().isEmpty())
                    .collect(Collectors.toList());

            if (lideres.isEmpty()) {
                return;
            }

            String htmlBody = construirHtmlReporteIncidencias(bajoStock, porCaducar);

            for (Empleado lider : lideres) {
                try {
                    MimeMessage message = mailSender.createMimeMessage();
                    MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                    if (!remitente.isBlank()) {
                        helper.setFrom(remitente);
                    }
                    helper.setTo(lider.getCorreo());
                    helper.setSubject("ALERTA AUTOMÁTICA DE INVENTARIO: Stock y Caducidades - Anakin's Super");
                    helper.setText(htmlBody, true);
                    mailSender.send(message);
                } catch (Exception ex) {
                    System.err.println(
                            "No se pudo enviar alerta de inventario a " + lider.getCorreo() + ": " + ex.getMessage());
                }
            }

            System.out.println(
                    "Alertas automáticas de inventario enviadas satisfactoriamente a " + lideres.size() + " líderes.");

        } catch (Exception e) {
            System.err.println("Error en la ejecución de AlertaProgramadaService: " + e.getMessage());
        }
    }

    private String construirHtmlReporteIncidencias(List<Producto> bajoStock, List<Producto> porCaducar) {
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        StringBuilder sb = new StringBuilder();

        sb.append(
                "<html><body style='font-family: Arial, sans-serif; background-color: #f8fafc; padding: 20px; color: #0f172a;'>");
        sb.append(
                "<div style='max-width: 650px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; border: 1px solid #e2e8f0; box-shadow: 0 4px 6px rgba(0,0,0,0.05);'>");

        sb.append("<div style='background-color: #0f172a; padding: 20px; text-align: center;'>");
        sb.append("<h2 style='color: #ffffff; margin: 0;'>Anakin's Super - Auditoría Automática</h2>");
        sb.append(
                "<p style='color: #94a3b8; margin: 4px 0 0 0; font-size: 13px;'>Monitoreo Programado de Riesgos de Inventario (")
                .append(fechaHoy).append(")</p>");
        sb.append("</div>");

        sb.append("<div style='padding: 24px;'>");
        sb.append(
                "<p style='font-size: 14px; line-height: 1.5;'>Estimado/a integrante del equipo directivo, el sistema ha detectado las siguientes incidencias que requieren atención preventiva:</p>");

        if (!bajoStock.isEmpty()) {
            sb.append("<div style='margin-top: 20px;'>");
            sb.append(
                    "<h3 style='color: #e11d48; margin: 0 0 8px 0; font-size: 15px;'>Productos con Stock Crítico (≤ 5 piezas)</h3>");
            sb.append(
                    "<table style='width: 100%; border-collapse: collapse; font-size: 12px; border: 1px solid #fecdd3;'>");
            sb.append(
                    "<tr style='background-color: #fff1f2; color: #991b1b; text-align: left;'><th style='padding: 8px;'>Código</th><th style='padding: 8px;'>Producto</th><th style='padding: 8px; text-align: center;'>Stock Actual</th></tr>");
            for (Producto p : bajoStock) {
                sb.append("<tr style='border-bottom: 1px solid #ffe4e6;'>")
                        .append("<td style='padding: 8px; font-family: monospace;'>").append(p.getCodigoBarras())
                        .append("</td>")
                        .append("<td style='padding: 8px;'><strong>").append(p.getNombre()).append("</strong> (")
                        .append(p.getCategoria()).append(")</td>")
                        .append("<td style='padding: 8px; text-align: center; color: #e11d48; font-weight: bold;'>")
                        .append(p.getStock()).append(" pz</td>")
                        .append("</tr>");
            }
            sb.append("</table></div>");
        }

        if (!porCaducar.isEmpty()) {
            sb.append("<div style='margin-top: 24px;'>");
            sb.append(
                    "<h3 style='color: #d97706; margin: 0 0 8px 0; font-size: 15px;'>⏳ Lotes Próximos a Caducar (Ventana de 15 Días)</h3>");
            sb.append(
                    "<table style='width: 100%; border-collapse: collapse; font-size: 12px; border: 1px solid #fde68a;'>");
            sb.append(
                    "<tr style='background-color: #fffbeb; color: #92400e; text-align: left;'><th style='padding: 8px;'>Código</th><th style='padding: 8px;'>Producto</th><th style='padding: 8px; text-align: center;'>Piezas en Riesgo</th></tr>");
            for (Producto p : porCaducar) {
                sb.append("<tr style='border-bottom: 1px solid #fef3c7;'>")
                        .append("<td style='padding: 8px; font-family: monospace;'>").append(p.getCodigoBarras())
                        .append("</td>")
                        .append("<td style='padding: 8px;'><strong>").append(p.getNombre()).append("</strong></td>")
                        .append("<td style='padding: 8px; text-align: center; color: #b45309; font-weight: bold;'>")
                        .append(p.getStock()).append(" pz</td>")
                        .append("</tr>");
            }
            sb.append("</table></div>");
        }

        sb.append(
                "<p style='margin-top: 24px; font-size: 12px; color: #64748b;'>Sugerencia: Ingrese al módulo de Compras o verifique promociones para acelerar la rotación de estos artículos.</p>");
        sb.append("</div>");

        sb.append(
                "<div style='background-color: #f8fafc; padding: 12px; text-align: center; border-top: 1px solid #e2e8f0; font-size: 11px; color: #94a3b8;'>");
        sb.append("Mensaje automático generado por Anakin's Super Core POS.");
        sb.append("</div>");

        sb.append("</div></body></html>");

        return sb.toString();
    }
}
