package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.minisuper.Super.model.Compra;
import com.minisuper.Super.model.DetalleCompra;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.Ticket;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {
    @Value("${spring.mail.username}")
    private String remitente;

        @Value("${app.mail.welcome-image-url}")
        private String welcomeImageUrl;

        private String imagenBienvenida() {
                return welcomeImageUrl.isBlank() ? "" : "<img src='"
                        + org.springframework.web.util.HtmlUtils.htmlEscape(welcomeImageUrl)
                        + "' alt='Imagen de bienvenida' width='400' height='400' />";
        }

        @Autowired
        private JavaMailSender mailSender;

        @Autowired
        private PdfService pdfService;

        public void enviarOrdenCompraProveedor(Compra compra) throws Exception {
                if (compra.getProveedor() == null || compra.getProveedor().getCorreo() == null
                                || compra.getProveedor().getCorreo().trim().isEmpty()) {
                        return;
                }

                String destinatario = compra.getProveedor().getCorreo().trim();
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Nueva Orden de Abastecimiento & Notas de Pedido - Anakin's Super");

                String fechaStr = compra.getFechaImpresion() != null
                                ? compra.getFechaImpresion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                : "";
                String horaStr = compra.getHoraImpresion() != null ? compra.getHoraImpresion().toString() : "";

                String provNombre = compra.getProveedor().getNombre() + " " + compra.getProveedor().getApellidoPaterno()
                                + (compra.getProveedor().getApellidoMaterno() != null
                                                ? " " + compra.getProveedor().getApellidoMaterno()
                                                : "");

                String empNombre = "Recepción de Almacén";
                if (compra.getEmpleado() != null) {
                        Empleado e = compra.getEmpleado();
                        empNombre = e.getNombre() + " " + e.getApellidoPaterno();
                }

                StringBuilder filasItems = new StringBuilder();
                if (compra.getDetalles() != null) {
                        for (DetalleCompra dt : compra.getDetalles()) {
                                String nom = dt.getProducto() != null ? dt.getProducto().getNombre() : "Producto";
                                String cod = dt.getProducto() != null ? dt.getProducto().getCodigoBarras() : "S/C";
                                BigDecimal precioUnitario = dt.getPrecio() != null ? dt.getPrecio() : BigDecimal.ZERO;
                                BigDecimal subtotal = precioUnitario.multiply(BigDecimal.valueOf(dt.getCantidad()));

                                filasItems.append("<tr style='border-bottom: 1px solid #e2e8f0;'>")
                                                .append("<td style='padding: 10px; text-align: center; font-weight: bold; color: #059669;'>+")
                                                .append(dt.getCantidad()).append("</td>")
                                                .append("<td style='padding: 10px;'><strong>").append(nom)
                                                .append("</strong><br><span style='font-size: 11px; color: #64748b; font-family: monospace;'>")
                                                .append(cod).append("</span></td>")
                                                .append("<td style='padding: 10px; text-align: right;'>$")
                                                .append(String.format("%.2f", precioUnitario)).append("</td>")
                                                .append("<td style='padding: 10px; text-align: right; font-weight: bold;'>$")
                                                .append(String.format("%.2f", subtotal)).append("</td>")
                                                .append("</tr>");
                        }
                }

                String notasHtml = "";
                if (compra.getNotas() != null && !compra.getNotas().trim().isEmpty()) {
                        notasHtml = "<div style='background-color: #fffbeb; border: 1px solid #fde68a; border-left: 4px solid #f59e0b; padding: 14px 18px; border-radius: 8px; margin: 20px 0; color: #92400e; font-size: 13px;'>"
                                        + "<strong style='display: block; margin-bottom: 4px; font-size: 14px;'>Sugerencias / Observaciones del Local:</strong>"
                                        + "<span style='font-style: italic;'>\"" + compra.getNotas().trim()
                                        + "\"</span>"
                                        + "</div>";
                }

                String totalInversion = compra.getTotalCompra() != null ? String.format("%.2f", compra.getTotalCompra())
                                : "0.00";

                String htmlMsg = "<html><body style='font-family: Arial, sans-serif; background-color: #f8fafc; padding: 20px; color: #0f172a;'>"
                                + "<div style='max-width: 650px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; border: 1px solid #e2e8f0; box-shadow: 0 4px 6px rgba(0,0,0,0.06);'>"
                                + "<div style='background-color: #0f172a; padding: 24px; text-align: center; color: #ffffff;'>"
                                + "<h2 style='margin: 0; font-size: 22px;'>Anakin's Super</h2>"
                                + "<p style='color: #94a3b8; margin: 6px 0 0 0; font-size: 13px; text-transform: uppercase; letter-spacing: 1px;'>Recepción de Mercancía en Almacén</p>"
                                + "</div>"
                                + "<div style='padding: 28px;'>"
                                + "<h3 style='margin-top: 0; color: #0f172a;'>Estimado/a socio/a comercial: <strong>"
                                + provNombre.trim() + "</strong></h3>"
                                + "<p style='color: #475569; line-height: 1.6;'>Confirmamos la recepción de los productos correspondientes a la orden de abasto con folio <strong>#"
                                + compra.getIdCompra() + "</strong>, registrada el día <strong>" + fechaStr + " "
                                + horaStr + "</strong> por el colaborador <strong>" + empNombre + "</strong>.</p>"
                                + notasHtml
                                + "<table style='width: 100%; border-collapse: collapse; font-size: 13px; margin: 20px 0; border: 1px solid #e2e8f0;'>"
                                + "<thead><tr style='background-color: #0f172a; color: #ffffff;'>"
                                + "<th style='padding: 10px; text-align: center;'>Cant.</th>"
                                + "<th style='padding: 10px; text-align: left;'>Descripción</th>"
                                + "<th style='padding: 10px; text-align: right;'>Costo U.</th>"
                                + "<th style='padding: 10px; text-align: right;'>Subtotal</th>"
                                + "</tr></thead>"
                                + "<tbody>" + filasItems + "</tbody>"
                                + "</table>"
                                + "<div style='text-align: right; padding: 12px; background-color: #f8fafc; border-radius: 6px; border: 1px solid #e2e8f0;'>"
                                + "<span style='font-size: 14px; font-weight: bold; color: #475569; margin-right: 12px;'>TOTAL INVERSIÓN:</span>"
                                + "<span style='font-size: 20px; font-weight: 900; color: #dc2626;'>$" + totalInversion
                                + " MXN</span>"
                                + "</div>"
                                + "<p style='color: #64748b; font-size: 12px; margin-top: 24px; line-height: 1.5;'>Se adjunta el comprobante digital oficial de almacén en formato PDF para sus registros contables y de embarque.</p>"
                                + "<p style='color: #334155; font-weight: bold; margin-top: 20px;'>Atentamente,<br>Departamento de Compras y Control de Inventarios<br>Anakin's Super</p>"
                                + "</div>"
                                + "<div style='background-color: #f8fafc; padding: 14px; text-align: center; border-top: 1px solid #e2e8f0; font-size: 12px; color: #94a3b8;'>"
                                + "Anakin's Super • C. Santa Rita #25, Frac. Hacienda la Parroquia • Tel: (229) 267-7486"
                                + "</div>"
                                + "</div></body></html>";

                helper.setText(htmlMsg, true);

                byte[] pdfBytes = pdfService.generarCompraPdf(compra);
                helper.addAttachment("Orden_Compra_Anakins_" + compra.getIdCompra() + ".pdf",
                                new ByteArrayResource(pdfBytes));

                mailSender.send(message);
        }

        public void enviarTicketCorreo(String destinatario, Ticket ticket, byte[] pdfBytes) throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("¡Gracias por tu compra! - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #f8fafc; padding: 20px;'>"
                                +
                                "<div style='max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.1);'>"
                                +
                                "<div style='background-color: #0f172a; padding: 20px; text-align: center;'>" +
                                "<h2 style='color: #ffffff; margin: 0;'>Anakin's Super</h2>" +
                                "<p style='color: #94a3b8; margin: 5px 0 0 0;'>Comprobante de Compra Electrónico</p>" +
                                "</div>" +
                                "<div style='padding: 30px; text-align: center;'>" +
                                "<h3 style='color: #1e293b; font-size: 20px;'>¡Hola! Gracias por tu preferencia.</h3>" +
                                "<p style='color: #475569; line-height: 1.6;'>Te informamos que tu compra con el <strong>Folio #"
                                + ticket.getIdTicket()
                                + "</strong> se ha registrado exitosamente en nuestro sistema.</p>" +
                                "<p style='color: #475569; line-height: 1.6;'>Hemos adjuntado a este correo tu ticket digital en formato PDF con todos los detalles de los artículos adquiridos.</p>"
                                +
                                "<div style='margin: 30px 0; padding: 20px; background-color: #f1f5f9; border-radius: 8px;'>"
                                +
                                "<h4 style='margin: 0 0 10px 0; color: #334155;'>Resumen de la operación</h4>" +
                                "<p style='margin: 5px 0; color: #475569;'><strong>Fecha:</strong> "
                                + ticket.getFechaImpresion() + " " + ticket.getHoraImpresion() + "</p>" +
                                "<p style='margin: 5px 0; color: #475569;'><strong>Método de pago:</strong> "
                                + ticket.getTipoPago() + "</p>" +
                                "<p style='margin: 5px 0; font-size: 18px; color: #4f46e5; font-weight: bold;'><strong>Total Pagado:</strong> $"
                                + ticket.getTotalVenta() + "</p>" +
                                "</div>" +
                                "<p style='color: #64748b; font-size: 13px;'>Si tienes alguna duda o aclaración, no dudes en visitarnos en la sucursal.</p>"
                                +
                                "</div>" +
                                "<div style='background-color: #f8fafc; padding: 15px; text-align: center; border-top: 1px solid #e2e8f0;'>"
                                +
                                "<p style='color: #94a3b8; font-size: 12px; margin: 0;'>Anakin's Super - Siempre contigo</p>"
                                +
                                "</div>" +
                                "</div>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addAttachment("Ticket_Compra_Anakins_" + ticket.getIdTicket() + ".pdf",
                                new ByteArrayResource(pdfBytes));

                mailSender.send(message);
        }

        public void enviarBienvenidaEmpleado(String destinatario, String nombre, String contrasenaPlana,
                        String idEmpleado, byte[] tarjetaDigital) throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("¡Bienvenido a Anakin's Super! 🎉");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF;'>"
                                +
                                "<h2 style='text-align: center; color: #000B3D;'>Bienvenido a <strong>Anakin's Super</strong></h2>"
                                +
                                "<div style='text-align: center;'>" +
                                imagenBienvenida()
                                +
                                "</div>" +
                                "<p>Hola, <strong>" + nombre + "</strong>,</p>" +
                                "<p>Nos complace darte la bienvenida al equipo de <strong>Anakin's Super</strong>.<br>"
                                +
                                "Estamos muy emocionados de contar con tu presencia y sabemos que serás una gran adición al equipo.</p>"
                                +
                                "<p>¡Gracias por unirte a nuestro equipo!</p>" +
                                "<p>Tu número de empleado es:</p>" +
                                "<p style='font-size: 18px; font-weight: bold; color: #0D47A1;'>" + idEmpleado + "</p>"
                                +
                                "<p>Tu contraseña de acceso es:</p>" +
                                "<p style='font-size: 18px; font-weight: bold; color: #0D47A1;'>" + contrasenaPlana
                                + "</p>" +
                                "<p>Tu tarjeta digital de acceso es:</p>" +
                                "<div style='text-align: center;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Tarjeta Digital' style='width: 600px; height: 350px;' />"
                                +
                                "</div>" +
                                "<p>Por favor, debes recordar tu contraseña. En caso de olvidarla, tendrás que contactar con tu gerente para asignarte otra.</p>"
                                +
                                "<br>" +
                                "<p>¡Esperamos trabajar juntos y lograr grandes cosas!</p>" +
                                "<p>Saludos cordiales,<br><strong>Anakin's Super</strong></p>" +
                                "<footer style='font-size: 12px; color: #888;'>" +
                                "<p>Si tienes alguna pregunta, no dudes en contactarnos.</p>" +
                                "</footer>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");

                mailSender.send(message);
        }

        public void enviarRestablecerPasswordEmpleado(String destinatario, String nombre, String nuevaContrasena,
                        String idEmpleado, byte[] tarjetaDigital) throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Restablecimiento de Credenciales de Acceso - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #f8fafc; padding: 20px; color: #0f172a;'>"
                                +
                                "<div style='max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 16px; overflow: hidden; border: 1px solid #e2e8f0; box-shadow: 0 10px 25px -5px rgba(15, 23, 42, 0.08);'>"
                                +
                                "<div style='background-color: #0f172a; padding: 28px 20px; text-align: center; color: #ffffff;'>"
                                +
                                "<h2 style='margin: 0; font-size: 22px; font-weight: 800;'>Anakin's Super</h2>" +
                                "<p style='color: #818cf8; margin: 6px 0 0 0; font-size: 13px; text-transform: uppercase; letter-spacing: 1px; font-weight: 700;'>Gestión Centralizada de Identidad y Accesos</p>"
                                +
                                "</div>" +
                                "<div style='padding: 32px;'>" +
                                "<h3 style='margin-top: 0; color: #0f172a; font-size: 18px;'>Hola, <strong>" + nombre
                                + "</strong></h3>" +
                                "<p style='color: #475569; line-height: 1.6;'>Por solicitud de la Gerencia o Administración del sistema, se ha generado una nueva clave provisional de acceso seguro para tu cuenta de colaborador.</p>"
                                +
                                "<div style='background-color: #f1f5f9; border-left: 4px solid #4f46e5; padding: 18px; border-radius: 8px; margin: 24px 0;'>"
                                +
                                "<p style='margin: 0 0 6px 0; color: #64748b; font-size: 12px; font-weight: bold;'>NÚMERO DE EMPLEADO (USUARIO):</p>"
                                +
                                "<p style='margin: 0 0 14px 0; font-size: 22px; font-weight: 900; color: #0f172a; font-family: monospace;'>"
                                + idEmpleado + "</p>" +
                                "<p style='margin: 0 0 6px 0; color: #64748b; font-size: 12px; font-weight: bold;'>NUEVA CONTRASEÑA ASIGNADA:</p>"
                                +
                                "<p style='margin: 0; font-size: 24px; font-weight: 900; color: #4f46e5; font-family: monospace; letter-spacing: 2px;'>"
                                + nuevaContrasena + "</p>" +
                                "</div>" +
                                "<p style='color: #475569; line-height: 1.6;'>A continuación te recordamos tu tarjeta digital y código de acceso para operaciones autorizadas:</p>"
                                +
                                "<div style='text-align: center; margin: 24px 0;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Tarjeta Digital Colaborador' style='width: 100%; max-width: 500px; border-radius: 12px; box-shadow: 0 4px 12px rgba(0,0,0,0.1);' />"
                                +
                                "</div>" +
                                "<div style='background-color: #fffbeb; border: 1px solid #fde68a; padding: 14px; border-radius: 8px; font-size: 12px; color: #92400e; margin-top: 20px;'>"
                                +
                                "Si no solicitaste este cambio, avisa a tu gerente."
                                +
                                "</div>" +
                                "<p style='color: #334155; font-weight: bold; margin-top: 28px;'>Atentamente,<br>Dirección General & Administración de Personal<br>Anakin's Super</p>"
                                +
                                "</div>" +
                                "<div style='background-color: #f8fafc; padding: 16px; text-align: center; border-top: 1px solid #e2e8f0; font-size: 12px; color: #94a3b8;'>"
                                +
                                "Anakin's Super • C. Santa Rita #25, Frac. Hacienda la Parroquia • Tel: (229) 267-7486"
                                +
                                "</div>" +
                                "</div></body></html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");

                mailSender.send(message);
        }

        public void enviarBienvenidaCliente(String destinatario, String nombre, byte[] tarjetaDigital)
                        throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("¡Bienvenido a Anakin's Super! 🎉");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF;'>"
                                +
                                "<h2 style='text-align: center; color: #000B3D;'>Bienvenido a <strong>Anakin's Super</strong></h2>"
                                +
                                "<div style='text-align: center;'>" +
                                imagenBienvenida()
                                +
                                "</div>" +
                                "<p>Hola, <strong>" + nombre + "</strong>,</p>" +
                                "<p>Nos complace darte la bienvenida como cliente frecuente a <strong>Anakin's Super</strong>.<br>"
                                +
                                "Estamos muy emocionados de que seas parte de nuestra comunidad.</p>" +
                                "<p>Tu tarjeta digital de cliente es:</p>" +
                                "<div style='text-align: center;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Tarjeta Digital' style='width: 600px; height: 350px;' />"
                                +
                                "</div>" +
                                "<br>" +
                                "<p>Saludos cordiales,<br><strong>Anakin's Super</strong></p>" +
                                "<footer style='font-size: 12px; color: #888;'>" +
                                "<p>Si tienes alguna pregunta, no dudes en contactarnos.</p>" +
                                "</footer>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");

                mailSender.send(message);
        }

        public void enviarBienvenidaProveedor(String destinatario, String nombre, String idProveedor,
                        byte[] tarjetaDigital) throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Registro Oficial de Proveedor Comercial - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #f8fafc; padding: 20px;'>"
                                +
                                "<div style='max-width: 600px; margin: 0 auto; background-color: #ffffff; border-radius: 12px; overflow: hidden; box-shadow: 0 4px 6px rgba(0,0,0,0.08);'>"
                                +
                                "<div style='background-color: #0f172a; padding: 24px; text-align: center;'>" +
                                "<h2 style='color: #ffffff; margin: 0; font-size: 22px;'>Anakin's Super</h2>" +
                                "<p style='color: #94a3b8; margin: 6px 0 0 0; text-transform: uppercase; letter-spacing: 1px; font-size: 12px;'>Padrón de Proveedores Autorizados</p>"
                                +
                                "</div>" +
                                "<div style='padding: 30px;'>" +
                                "<h3 style='color: #0f172a; font-size: 18px; margin-top: 0;'>Estimado/a socio/a comercial: <strong>"
                                + nombre + "</strong></h3>" +
                                "<p style='color: #475569; line-height: 1.6;'>Nos complace notificarle que ha quedado debidamente registrado en nuestro directorio oficial de proveedores y abastecimiento de <strong>Anakin's Super</strong>.</p>"
                                +
                                "<div style='background-color: #f1f5f9; padding: 16px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #4f46e5;'>"
                                +
                                "<p style='margin: 0; color: #64748b; font-size: 12px; font-weight: bold;'>FOLIO DE IDENTIFICACIÓN COMERCIAL (ID):</p>"
                                +
                                "<p style='margin: 4px 0 0 0; font-family: monospace; font-size: 16px; font-weight: bold; color: #0f172a;'>"
                                + idProveedor + "</p>" +
                                "</div>" +
                                "<p style='color: #475569; line-height: 1.6;'>A continuación encontrará su credencial institucional de socio comercial con código QR de acceso para entrega y verificación de mercancía en almacén:</p>"
                                +
                                "<div style='text-align: center; margin: 25px 0;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Credencial Socio Comercial' style='width: 100%; max-width: 500px; border-radius: 12px;' />"
                                +
                                "</div>" +
                                "<p style='color: #475569; line-height: 1.6;'>Esperamos forjar una relación comercial productiva, transparente y duradera.</p>"
                                +
                                "<p style='color: #334155; font-weight: bold; margin-top: 24px;'>Atentamente,<br>Departamento de Compras y Logística<br>Anakin's Super</p>"
                                +
                                "</div>" +
                                "<div style='background-color: #f8fafc; padding: 16px; text-align: center; border-top: 1px solid #e2e8f0;'>"
                                +
                                "<p style='color: #94a3b8; font-size: 12px; margin: 0;'>Para facturación y pagos comuníquese al teléfono (229) 267-7486.</p>"
                                +
                                "</div>" +
                                "</div>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");

                mailSender.send(message);
        }

        public void enviarAvisoCambioCorreoProveedorViejo(String destinatario, String correoNuevo, String nombre)
                        throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Aviso de Seguridad: Actualización de Correo Comercial - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF; padding: 20px;'>"
                                +
                                "<div style='max-width: 600px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 8px; padding: 24px;'>"
                                +
                                "<h2 style='color: #0f172a; margin-top: 0;'>Aviso de Actualización de Correo Comercial</h2>"
                                +
                                "<p>Estimado/a socio/a comercial <strong>" + nombre + "</strong>,</p>" +
                                "<p>Le informamos que la dirección de correo electrónico vinculada a su cuenta de proveedor en <strong>Anakin's Super</strong> ha sido modificada.</p>"
                                +
                                "<p>La nueva dirección asignada en sistema es: <strong>" + correoNuevo + "</strong></p>"
                                +
                                "<div style='background-color: #fffbeb; border-left: 4px solid #d97706; padding: 12px; margin: 20px 0; color: #92400e;'>"
                                +
                                "<strong>Aviso de Seguridad:</strong> Si su empresa no solicitó ni autorizó esta modificación, por favor contacte de inmediato al área administrativa al <strong>(229) 267-7486</strong>."
                                +
                                "</div>" +
                                "<p style='color: #64748b;'>Atentamente,<br><strong>Anakin's Super - Administración de Proveedores</strong></p>"
                                +
                                "</div>" +
                                "</body></html>";

                helper.setText(htmlMsg, true);
                mailSender.send(message);
        }

        public void enviarAvisoCambioCorreoProveedorNuevo(String destinatario, String nombre, String idProveedor,
                        byte[] tarjetaDigital) throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Confirmación de Nueva Cuenta Comercial - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF; padding: 20px;'>"
                                +
                                "<div style='max-width: 600px; margin: 0 auto; border: 1px solid #e2e8f0; border-radius: 8px; padding: 24px;'>"
                                +
                                "<h2 style='color: #0f172a; text-align: center; margin-top: 0;'>Confirmación de Correo Comercial</h2>"
                                +
                                "<p>Estimado/a <strong>" + nombre + "</strong>,</p>" +
                                "<p>Le confirmamos que esta dirección electrónica ha sido registrada exitosamente como el canal oficial de comunicación para su registro de proveedor con ID <strong>"
                                + idProveedor + "</strong> en Anakin's Super.</p>" +
                                "<p>Adjuntamos nuevamente su ficha digital actualizada para la entrega de pedidos en almacén:</p>"
                                +
                                "<div style='text-align: center; margin: 20px 0;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Ficha Socio Comercial' style='width: 100%; max-width: 500px; border-radius: 10px;' />"
                                +
                                "</div>" +
                                "<p style='color: #64748b;'>Atentamente,<br><strong>Anakin's Super - Compras y Abastecimiento</strong></p>"
                                +
                                "</div>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");
                mailSender.send(message);
        }

        public void enviarAvisoCambioCorreoViejo(String destinatario, String correoNuevo, String nombre)
                        throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Aviso de Seguridad - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF;'>"
                                +
                                "<h2 style='color: #000B3D;'>Aviso de Actualización de Correo</h2>" +
                                "<p>Hola, <strong>" + nombre + "</strong>,</p>" +
                                "<p>Te informamos que el correo electrónico asociado a tu cuenta de cliente frecuente en Anakin's Super ha sido modificado exitosamente.</p>"
                                +
                                "<p>El nuevo correo registrado es: <strong>" + correoNuevo + "</strong></p>" +
                                "<p style='color: #d97706;'><em>Nota de Seguridad:</em> Si tú no realizaste o autorizaste este cambio, por favor contacta inmediatamente a la sucursal al teléfono <strong>(229) 267-7486</strong>.</p>"
                                +
                                "<br><p>Saludos cordiales,<br><strong>Anakin's Super</strong></p>" +
                                "</body></html>";

                helper.setText(htmlMsg, true);
                mailSender.send(message);
        }

        public void enviarAvisoCambioCorreoNuevo(String destinatario, String nombre, byte[] tarjetaDigital)
                        throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("¡Bienvenido a tu nuevo correo! - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF;'>"
                                +
                                "<h2 style='text-align: center; color: #000B3D;'>Actualización Exitosa en <strong>Anakin's Super</strong></h2>"
                                +
                                "<div style='text-align: center;'>" +
                                imagenBienvenida()
                                +
                                "</div>" +
                                "<p>Hola, <strong>" + nombre + "</strong>,</p>" +
                                "<p>Te confirmamos que este correo ha sido vinculado exitosamente a tu cuenta de cliente frecuente debido a una actualización solicitada en mostrador.</p>"
                                +
                                "<p>Adjuntamos nuevamente tu tarjeta digital para que la tengas a la mano y sigas acumulando tus beneficios al pagar.</p>"
                                +
                                "<div style='text-align: center;'>" +
                                "<img src='cid:tarjetaGenerada' alt='Tarjeta Digital' style='width: 600px; height: 350px;' />"
                                +
                                "</div>" +
                                "<br><p>Saludos cordiales,<br><strong>Anakin's Super</strong></p>" +
                                "<footer style='font-size: 12px; color: #888;'>" +
                                "<p>Si tienes alguna pregunta, contacta a la sucursal al <strong>(229) 267-7486</strong>.</p>"
                                +
                                "</footer>" +
                                "</body>" +
                                "</html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");
                mailSender.send(message);
        }

        public void enviarActualizacionTarjeta(String destinatario, String nombre, byte[] tarjetaDigital)
                        throws Exception {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                if (!remitente.isBlank()) {
                    helper.setFrom(remitente);
                }

                helper.setTo(destinatario);
                helper.setSubject("Nueva Tarjeta Digital Asignada - Anakin's Super");

                String htmlMsg = "<html>" +
                                "<body style='font-family: Arial, sans-serif; font-size: 14px; background-color: #FFFFFF;'>"
                                +
                                "<h2 style='color: #000B3D;'>Actualización de Tarjeta (Monedero Electrónico)</h2>" +
                                "<p>Hola, <strong>" + nombre + "</strong>,</p>" +
                                "<p>Te informamos que se ha vinculado de manera exitosa una nueva tarjeta a tu perfil de cliente frecuente.</p>"
                                +
                                "<p>Aquí tienes tu nueva tarjeta digital para su uso desde tu celular:</p>" +
                                "<div style='text-align: center;'><img src='cid:tarjetaGenerada' alt='Tarjeta Digital' style='width: 600px; height: 350px;' /></div>"
                                +
                                "<br><p>Si tú no solicitaste el reemplazo o vinculación de esta tarjeta, por favor contacta a la sucursal al <strong>(229) 267-7486</strong>.</p>"
                                +
                                "<br><p>Saludos cordiales,<br><strong>Anakin's Super</strong></p>" +
                                "</body></html>";

                helper.setText(htmlMsg, true);
                helper.addInline("tarjetaGenerada", new ByteArrayResource(tarjetaDigital), "image/png");
                mailSender.send(message);
        }
}
