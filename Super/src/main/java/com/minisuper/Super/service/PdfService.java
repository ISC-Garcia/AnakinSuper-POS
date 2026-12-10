package com.minisuper.Super.service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfPageEventHelper;
import com.itextpdf.text.pdf.PdfTemplate;
import com.itextpdf.text.pdf.PdfWriter;
import com.minisuper.Super.dto.LoteDTO;
import com.minisuper.Super.model.Cliente;
import com.minisuper.Super.model.Compra;
import com.minisuper.Super.model.ConfiguracionSucursal;
import com.minisuper.Super.model.DetalleCompra;
import com.minisuper.Super.model.DetalleTicket;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.OperacionCaja;
import com.minisuper.Super.model.Ticket;
import com.minisuper.Super.repository.ClienteRepository;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.utils.NumeroALetras;

@Service
public class PdfService {

        @Autowired
        private EmpleadoRepository empleadoRepository;
        @Autowired
        private ClienteRepository clienteRepository;
        @Autowired
        private ConfiguracionSucursalService sucursalService;

        private static class PiePaginaInventarioEvent extends PdfPageEventHelper {
                private PdfTemplate tpl;
                private BaseFont bf;
                private String textoGenerado;

                public PiePaginaInventarioEvent(BaseFont bf, String textoGenerado) {
                        this.bf = bf;
                        this.textoGenerado = textoGenerado;
                }

                @Override
                public void onOpenDocument(PdfWriter writer, Document document) {
                        tpl = writer.getDirectContent().createTemplate(60, 20);
                }

                @Override
                public void onEndPage(PdfWriter writer, Document document) {
                        PdfContentByte cb = writer.getDirectContent();
                        String texto = textoGenerado + " - Página " + writer.getPageNumber() + " de ";

                        cb.beginText();
                        cb.setFontAndSize(bf, 8);
                        cb.setColorFill(new BaseColor(100, 116, 139));
                        float x = document.left();
                        float y = document.bottom() - 15;
                        cb.setTextMatrix(x, y);
                        cb.showText(texto);
                        float len = bf.getWidthPoint(texto, 8);
                        cb.endText();

                        cb.addTemplate(tpl, x + len, y);
                }

                @Override
                public void onCloseDocument(PdfWriter writer, Document document) {
                        tpl.beginText();
                        tpl.setFontAndSize(bf, 8);
                        tpl.setColorFill(new BaseColor(100, 116, 139));
                        tpl.setTextMatrix(0, 0);
                        tpl.showText(String.valueOf(writer.getPageNumber() - 1));
                        tpl.endText();
                }
        }

        public byte[] generarReporteInventarioPdf(List<LoteDTO> lotes, boolean incluirStock, Empleado empleado)
                        throws Exception {
                ConfiguracionSucursal conf = sucursalService.obtenerConfiguracion();
                Document document = new Document(PageSize.LETTER.rotate(), 30, 30, 35, 45);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                PdfWriter writer = PdfWriter.getInstance(document, out);

                BaseFont baseFont;
                try {
                        baseFont = BaseFont.createFont("C:\\Windows\\Fonts\\Arial.ttf", BaseFont.IDENTITY_H,
                                        BaseFont.EMBEDDED);
                } catch (Exception e) {
                        baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
                }

                String fechaHora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
                String empId = (empleado != null && empleado.getIdEmpleado() != null)
                                ? empleado.getIdEmpleado().toString()
                                : "1";
                String empNombre = (empleado != null)
                                ? (empleado.getNombre() + " " + empleado.getApellidoPaterno()
                                                + (empleado.getApellidoMaterno() != null
                                                                ? " " + empleado.getApellidoMaterno()
                                                                : ""))
                                                .trim()
                                : "Administrador";

                String pieTexto = "Generado el " + fechaHora + " por: [" + empId + "] " + empNombre;
                writer.setPageEvent(new PiePaginaInventarioEvent(baseFont, pieTexto));

                document.open();

                BaseColor azulMarino = new BaseColor(15, 23, 42);
                BaseColor grisPizarra = new BaseColor(71, 85, 105);
                BaseColor grisFondoFila = new BaseColor(248, 250, 252);
                BaseColor bordeGris = new BaseColor(226, 232, 240);

                Font fontTitulo = new Font(baseFont, 16, Font.BOLD, azulMarino);
                Font fontSubtitulo = new Font(baseFont, 11, Font.BOLD, grisPizarra);
                Font fontMeta = new Font(baseFont, 9, Font.NORMAL, grisPizarra);
                Font fontHeaderTabla = new Font(baseFont, 9, Font.BOLD, BaseColor.WHITE);
                Font fontCeldas = new Font(baseFont, 8, Font.NORMAL, azulMarino);
                Font fontCeldasBold = new Font(baseFont, 8, Font.BOLD, azulMarino);
                Font fontLineaConteo = new Font(baseFont, 8, Font.NORMAL, new BaseColor(148, 163, 184));

                PdfPTable headerTable = new PdfPTable(2);
                headerTable.setWidthPercentage(100);
                headerTable.setWidths(new float[] { 65f, 35f });

                PdfPCell cellLeft = new PdfPCell();
                cellLeft.setBorder(Rectangle.NO_BORDER);
                cellLeft.addElement(new Paragraph(conf.getNombreComercial().toUpperCase(), fontTitulo));
                String tipoReporte = incluirStock ? "REPORTE DE INVENTARIO VALORIZADO Y EXISTENCIAS"
                                : "HOJA DE AUDITORÍA FÍSICA / CONTEO CIEGO DE ALMACÉN";
                cellLeft.addElement(new Paragraph(tipoReporte, fontSubtitulo));
                cellLeft.addElement(new Paragraph("Dirección: " + conf.getDireccion() + " | Tel: " + conf.getTelefono(),
                                fontMeta));
                headerTable.addCell(cellLeft);

                PdfPCell cellRight = new PdfPCell();
                cellRight.setBorder(Rectangle.NO_BORDER);
                cellRight.setHorizontalAlignment(Element.ALIGN_RIGHT);
                Paragraph pFecha = new Paragraph(
                                "Fecha Auditoría: "
                                                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                                fontMeta);
                pFecha.setAlignment(Element.ALIGN_RIGHT);
                Paragraph pAuditor = new Paragraph("Auditor: [" + empId + "] " + empNombre, fontMeta);
                pAuditor.setAlignment(Element.ALIGN_RIGHT);
                Paragraph pTipo = new Paragraph(
                                incluirStock ? "Modo: Existencias Sistemáticas" : "Modo: Conteo Ciego a Lápiz",
                                fontMeta);
                pTipo.setAlignment(Element.ALIGN_RIGHT);

                cellRight.addElement(pFecha);
                cellRight.addElement(pAuditor);
                cellRight.addElement(pTipo);
                headerTable.addCell(cellRight);

                document.add(headerTable);
                document.add(new Paragraph(" "));

                PdfPTable table = new PdfPTable(6);
                table.setWidthPercentage(100);
                table.setWidths(new float[] { 14f, 32f, 18f, 10f, 13f, 13f });
                table.setHeaderRows(1);

                String[] titulos = { "CÓDIGO", "DESCRIPCIÓN DEL PRODUCTO", "DEPARTAMENTO", "LOTE", "F. CADUCIDAD",
                                incluirStock ? "STOCK SISTEMA" : "CONTEO FÍSICO" };

                for (String titulo : titulos) {
                        PdfPCell c = new PdfPCell(new Phrase(titulo, fontHeaderTabla));
                        c.setBackgroundColor(azulMarino);
                        c.setPadding(6);
                        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                        if (titulo.equals("LOTE") || titulo.equals("F. CADUCIDAD") || titulo.contains("STOCK")
                                        || titulo.contains("CONTEO")) {
                                c.setHorizontalAlignment(Element.ALIGN_CENTER);
                        } else {
                                c.setHorizontalAlignment(Element.ALIGN_LEFT);
                        }
                        c.setBorderColor(azulMarino);
                        table.addCell(c);
                }

                int totalPiezas = 0;
                int rowIndex = 0;

                for (LoteDTO lote : lotes) {
                        BaseColor bgColor = (rowIndex % 2 == 1) ? grisFondoFila : BaseColor.WHITE;
                        totalPiezas += (lote.getStock() != null ? lote.getStock() : 0);

                        PdfPCell cCodigo = new PdfPCell(
                                        new Phrase(lote.getCodigoBarras() != null ? lote.getCodigoBarras() : "S/C",
                                                        fontCeldasBold));
                        cCodigo.setPadding(5);
                        cCodigo.setBackgroundColor(bgColor);
                        cCodigo.setBorderColor(bordeGris);
                        table.addCell(cCodigo);

                        PdfPCell cNombre = new PdfPCell(new Phrase(
                                        lote.getNombreProducto() != null ? lote.getNombreProducto() : "Sin descripción",
                                        fontCeldas));
                        cNombre.setPadding(5);
                        cNombre.setBackgroundColor(bgColor);
                        cNombre.setBorderColor(bordeGris);
                        table.addCell(cNombre);

                        PdfPCell cCat = new PdfPCell(new Phrase(
                                        lote.getCategoria() != null ? lote.getCategoria() : "General", fontCeldas));
                        cCat.setPadding(5);
                        cCat.setBackgroundColor(bgColor);
                        cCat.setBorderColor(bordeGris);
                        table.addCell(cCat);

                        PdfPCell cLote = new PdfPCell(new Phrase(
                                        lote.getIdLote() != null ? "#" + lote.getIdLote() : "-", fontCeldasBold));
                        cLote.setPadding(5);
                        cLote.setHorizontalAlignment(Element.ALIGN_CENTER);
                        cLote.setBackgroundColor(bgColor);
                        cLote.setBorderColor(bordeGris);
                        table.addCell(cLote);

                        String caducidadStr = lote.getFechaCaducidad() != null
                                        ? lote.getFechaCaducidad().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                        : "N/A";
                        PdfPCell cCad = new PdfPCell(new Phrase(caducidadStr, fontCeldas));
                        cCad.setPadding(5);
                        cCad.setHorizontalAlignment(Element.ALIGN_CENTER);
                        cCad.setBackgroundColor(bgColor);
                        cCad.setBorderColor(bordeGris);
                        table.addCell(cCad);

                        PdfPCell cStock = incluirStock
                                        ? new PdfPCell(new Phrase(
                                                        lote.getStock() != null ? lote.getStock() + " pz" : "0 pz",
                                                        fontCeldasBold))
                                        : new PdfPCell(new Phrase("[  _______  ] pz", fontLineaConteo));
                        cStock.setPadding(5);
                        cStock.setHorizontalAlignment(Element.ALIGN_CENTER);
                        cStock.setBackgroundColor(bgColor);
                        cStock.setBorderColor(bordeGris);
                        table.addCell(cStock);

                        rowIndex++;
                }

                document.add(table);

                if (incluirStock) {
                        document.add(new Paragraph(" "));
                        Paragraph pTotales = new Paragraph("TOTAL REGISTROS: " + lotes.size()
                                        + " Lotes  |  TOTAL PIEZAS FÍSICAS EN SISTEMA: " + totalPiezas + " Unidades",
                                        fontSubtitulo);
                        pTotales.setAlignment(Element.ALIGN_RIGHT);
                        document.add(pTotales);
                } else {
                        document.add(new Paragraph(" "));
                        PdfPTable firmas = new PdfPTable(2);
                        firmas.setWidthPercentage(80);
                        firmas.setHorizontalAlignment(Element.ALIGN_CENTER);

                        PdfPCell f1 = new PdfPCell(new Phrase(
                                        "\n\n_____________________________________\nFirma del Auditor / Empleado",
                                        fontMeta));
                        f1.setBorder(Rectangle.NO_BORDER);
                        f1.setHorizontalAlignment(Element.ALIGN_CENTER);

                        PdfPCell f2 = new PdfPCell(new Phrase(
                                        "\n\n_____________________________________\nFirma de Validación de Gerencia",
                                        fontMeta));
                        f2.setBorder(Rectangle.NO_BORDER);
                        f2.setHorizontalAlignment(Element.ALIGN_CENTER);

                        firmas.addCell(f1);
                        firmas.addCell(f2);
                        document.add(firmas);
                }

                document.close();
                return out.toByteArray();
        }

        public byte[] generarTicketPdf(Ticket ticket) throws Exception {
                ConfiguracionSucursal conf = sucursalService.obtenerConfiguracion();
                Document document = new Document(new Rectangle(160, 690), 5, 5, 1, 5);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                PdfWriter.getInstance(document, out);
                document.open();

                String fontPath = "C:\\Windows\\Fonts\\Arial.ttf";
                BaseFont baseFont;
                try {
                        baseFont = BaseFont.createFont(fontPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                } catch (Exception e) {
                        baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
                }

                Font boldFont = new Font(baseFont, 9, Font.BOLD);
                Font normalFont = new Font(baseFont, 8);
                Font codeFont = new Font(baseFont, 6.5f, Font.NORMAL, new BaseColor(100, 116, 139));
                Font tableBold = new Font(baseFont, 7, Font.BOLD);
                Font fiscalFont = new Font(baseFont, 7.5f);

                Paragraph header = new Paragraph(conf.getNombreComercial().toUpperCase() + "\n", boldFont);
                header.setAlignment(Element.ALIGN_CENTER);
                document.add(header);

                try {
                        java.net.URL logoUrl = getClass().getResource("/logo.png");
                        if (logoUrl != null) {
                                Image logo = Image.getInstance(logoUrl);
                                logo.scaleToFit(60, 60);
                                logo.setAlignment(Element.ALIGN_CENTER);
                                document.add(logo);
                        }
                } catch (Exception ignored) {
                }

                Paragraph addressInfo = new Paragraph(
                                conf.getRazonSocial() + "\nRFC: " + conf.getRfc() + "\nDirección: "
                                                + conf.getDireccion() + "\nTel: " + conf.getTelefono() + "\n\n",
                                normalFont);
                addressInfo.setAlignment(Element.ALIGN_CENTER);
                document.add(addressInfo);
                document.add(new Paragraph("--------------------------------------------------\n", boldFont));

                PdfPTable table = new PdfPTable(4);
                table.setWidthPercentage(100);
                table.setWidths(new float[] { 7f, 17f, 8.5f, 8.5f });

                table.addCell(getCell("CANT.", tableBold, Element.ALIGN_LEFT));
                table.addCell(getCell("PRODUCTO", tableBold, Element.ALIGN_LEFT));
                table.addCell(getCell("PRECIO", tableBold, Element.ALIGN_LEFT));
                table.addCell(getCell("TOTAL", tableBold, Element.ALIGN_LEFT));

                BigDecimal total = BigDecimal.ZERO;
                int totalArticulos = 0;
                BigDecimal descuentonFinal = BigDecimal.ZERO;

                BigDecimal totalGravadoConIva = BigDecimal.ZERO;
                BigDecimal totalExento = BigDecimal.ZERO;

                for (DetalleTicket dt : ticket.getDetalles()) {
                        totalArticulos += dt.getCantidad();

                        table.addCell(getCell(String.valueOf(dt.getCantidad()), normalFont, Element.ALIGN_LEFT));

                        String nombreProd = dt.getProducto() != null ? dt.getProducto().getNombre() : "Producto";
                        if (nombreProd.length() > 22) {
                                nombreProd = nombreProd.substring(0, 22);
                        }
                        String codBarras = (dt.getProducto() != null && dt.getProducto().getCodigoBarras() != null)
                                        ? dt.getProducto().getCodigoBarras()
                                        : "";

                        Paragraph pProd = new Paragraph();
                        pProd.add(new Chunk(nombreProd + "\n", normalFont));
                        pProd.add(new Chunk("Cód: " + codBarras, codeFont));
                        PdfPCell cellProd = new PdfPCell(pProd);
                        cellProd.setBorder(Rectangle.NO_BORDER);
                        cellProd.setHorizontalAlignment(Element.ALIGN_LEFT);
                        table.addCell(cellProd);

                        table.addCell(getCell("$" + dt.getPrecio().setScale(2, RoundingMode.HALF_UP), normalFont,
                                        Element.ALIGN_LEFT));

                        BigDecimal subtotalFila = dt.getPrecio().multiply(new BigDecimal(dt.getCantidad())).setScale(2,
                                        RoundingMode.HALF_UP);
                        table.addCell(getCell("$" + subtotalFila, normalFont, Element.ALIGN_LEFT));

                        total = total.add(subtotalFila);
                        BigDecimal subtotalItemFinal = subtotalFila;

                        if (dt.getDescuentoAplicado() != null
                                        && dt.getDescuentoAplicado().compareTo(BigDecimal.ZERO) > 0) {
                                descuentonFinal = descuentonFinal.add(dt.getDescuentoAplicado()).setScale(2,
                                                RoundingMode.HALF_UP);
                                PdfPCell cellDescuento = new PdfPCell(new Phrase("Descuento: -$"
                                                + dt.getDescuentoAplicado().setScale(2, RoundingMode.HALF_UP),
                                                normalFont));
                                cellDescuento.setColspan(3);
                                cellDescuento.setBorder(PdfPCell.NO_BORDER);
                                table.addCell(cellDescuento);

                                subtotalItemFinal = subtotalFila.subtract(dt.getDescuentoAplicado());
                                PdfPCell cellSubtotalDesc = new PdfPCell(new Phrase(
                                                "$" + subtotalItemFinal.setScale(2, RoundingMode.HALF_UP), normalFont));
                                cellSubtotalDesc.setHorizontalAlignment(Element.ALIGN_LEFT);
                                cellSubtotalDesc.setBorder(PdfPCell.NO_BORDER);
                                table.addCell(cellSubtotalDesc);
                        }

                        BigDecimal tasa = dt.getTasaIva() != null ? dt.getTasaIva()
                                        : (dt.getProducto() != null && dt.getProducto().getTasaIva() != null
                                                        ? dt.getProducto().getTasaIva()
                                                        : new BigDecimal("0.16"));

                        if (tasa.compareTo(BigDecimal.ZERO) > 0) {
                                totalGravadoConIva = totalGravadoConIva.add(subtotalItemFinal);
                        } else {
                                totalExento = totalExento.add(subtotalItemFinal);
                        }
                }
                document.add(table);
                document.add(new Paragraph("-------------------------------------------------------\n",
                                new Font(baseFont, 8, Font.BOLD)));

                BigDecimal totalFinal = total;
                if (descuentonFinal.compareTo(BigDecimal.ZERO) > 0) {
                        Paragraph pSub = new Paragraph("SUBTOTAL: $" + total.setScale(2, RoundingMode.HALF_UP),
                                        new Font(baseFont, 8, Font.BOLD));
                        pSub.setAlignment(Element.ALIGN_RIGHT);
                        document.add(pSub);

                        totalFinal = total.subtract(descuentonFinal).setScale(2, RoundingMode.HALF_UP);
                        Paragraph pDesc = new Paragraph(
                                        "Descuentos: -$" + descuentonFinal.setScale(2, RoundingMode.HALF_UP),
                                        new Font(baseFont, 8, Font.BOLD));
                        pDesc.setAlignment(Element.ALIGN_RIGHT);
                        document.add(pDesc);
                }

                Paragraph pTotal = new Paragraph("TOTAL: $" + totalFinal.setScale(2, RoundingMode.HALF_UP),
                                new Font(baseFont, 9, Font.BOLD));
                pTotal.setAlignment(Element.ALIGN_RIGHT);
                document.add(pTotal);

                document.add(new Paragraph("-------------------------------------------------------\n", normalFont));
                Paragraph pDesgloseTitulo = new Paragraph("DESGLOSE DE IMPUESTOS", new Font(baseFont, 8, Font.BOLD));
                document.add(pDesgloseTitulo);

                BigDecimal base16 = totalGravadoConIva.divide(new BigDecimal("1.16"), 4, RoundingMode.HALF_UP)
                                .setScale(2, RoundingMode.HALF_UP);
                BigDecimal iva16 = totalGravadoConIva.subtract(base16).setScale(2, RoundingMode.HALF_UP);

                document.add(new Paragraph("Base Gravable (16%): $" + base16, fiscalFont));
                document.add(new Paragraph("IVA Trasladado (16%): $" + iva16, fiscalFont));
                document.add(new Paragraph(
                                "Artículos Tasa 0% / Exentos: $" + totalExento.setScale(2, RoundingMode.HALF_UP),
                                fiscalFont));
                document.add(new Paragraph("-------------------------------------------------------\n", normalFont));

                BigDecimal recibido = ticket.getMontoEntregado() != null ? ticket.getMontoEntregado() : BigDecimal.ZERO;
                BigDecimal pEfec = ticket.getPagoEfectivo() != null ? ticket.getPagoEfectivo() : BigDecimal.ZERO;
                BigDecimal pDeb = ticket.getPagoDebito() != null ? ticket.getPagoDebito() : BigDecimal.ZERO;
                BigDecimal pPts = ticket.getPagoPuntos() != null ? ticket.getPagoPuntos() : BigDecimal.ZERO;

                StringBuilder metodoPago = new StringBuilder(
                                "Método de pago: " + ticket.getTipoPago().toUpperCase() + "\n");
                if (pEfec.compareTo(BigDecimal.ZERO) > 0) {
                        metodoPago.append("Pago en Efectivo: $").append(String.format("%.2f", pEfec)).append("\n");
                        BigDecimal cambio = recibido.subtract(pEfec).setScale(2, RoundingMode.HALF_UP);
                        if (cambio.compareTo(BigDecimal.ZERO) < 0)
                                cambio = BigDecimal.ZERO;
                        metodoPago.append("Efectivo entregado: $").append(String.format("%.2f", recibido)).append("\n");
                        metodoPago.append("Cambio: $").append(String.format("%.2f", cambio)).append("\n");
                }
                if (pDeb.compareTo(BigDecimal.ZERO) > 0) {
                        metodoPago.append("Pago con Tarjeta: $").append(String.format("%.2f", pDeb)).append("\n");
                }
                if (pPts.compareTo(BigDecimal.ZERO) > 0) {
                        metodoPago.append("Pago con Puntos: $").append(String.format("%.2f", pPts)).append("\n");
                }

                document.add(new Paragraph(metodoPago.toString(), normalFont));
                document.add(new Paragraph("\n*****" + NumeroALetras.convertirCantidadALetras(totalFinal) + "*****\n",
                                normalFont));
                document.add(new Paragraph("TOTAL DE ARTÍCULOS: " + totalArticulos, normalFont));

                Empleado emp = empleadoRepository.findById(ticket.getIdEmpleado()).orElse(null);
                String nombreCajero = "EMPLEADO " + ticket.getIdEmpleado();
                if (emp != null) {
                        nombreCajero = emp.getNombre() + " " + emp.getApellidoPaterno()
                                        + (emp.getApellidoMaterno() != null ? " " + emp.getApellidoMaterno() : "");
                }
                document.add(new Paragraph("\nLE ATENDIÓ: " + nombreCajero.toUpperCase(), normalFont));

                document.add(new Paragraph(
                                "Fecha: " + ticket.getFechaImpresion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                                + " " + ticket.getHoraImpresion(),
                                normalFont));
                document.add(new Paragraph("***FOLIO: " + ticket.getIdTicket() + "***",
                                new Font(baseFont, 8, Font.BOLD)));

                String nombreCliente = "PÚBLICO GENERAL";
                if (ticket.getIdCliente() != null && !ticket.getIdCliente().equals("1")) {
                        Cliente cli = clienteRepository.findById(ticket.getIdCliente()).orElse(null);
                        if (cli != null) {
                                nombreCliente = cli.getNombre() + " " + cli.getApellidoPaterno()
                                                + (cli.getApellidoMaterno() != null ? " " + cli.getApellidoMaterno()
                                                                : "");
                        }
                }
                document.add(new Paragraph("\nCliente: " + nombreCliente.toUpperCase(), normalFont));

                Paragraph pLema = new Paragraph("\n\"" + conf.getLemaTicket() + "\"",
                                new Font(baseFont, 8, Font.ITALIC));
                pLema.setAlignment(Element.ALIGN_CENTER);
                document.add(pLema);

                Paragraph footer = new Paragraph(conf.getPieTicket() + "\n",
                                new Font(baseFont, 8, Font.BOLD));
                footer.setAlignment(Element.ALIGN_CENTER);
                document.add(footer);

                document.close();
                return out.toByteArray();
        }

        public byte[] generarTicketCajaPdf(OperacionCaja op, BigDecimal saldoAnterior, BigDecimal saldoNuevo)
                        throws Exception {
                ConfiguracionSucursal conf = sucursalService.obtenerConfiguracion();
                Document document = new Document(new Rectangle(160, 666), 5, 5, 1, 1);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                PdfWriter.getInstance(document, out);
                document.open();

                String fontPath = "C:\\Windows\\Fonts\\Arial.ttf";
                BaseFont baseFont = BaseFont.createFont(fontPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                Font boldFont = new Font(baseFont, 9, Font.BOLD);
                Font normalFont = new Font(baseFont, 7);

                Paragraph header = new Paragraph(conf.getNombreComercial().toUpperCase() + "\n", boldFont);
                header.setAlignment(Element.ALIGN_CENTER);
                document.add(header);

                try {
                        java.net.URL logoUrl = getClass().getResource("/logo.png");
                        if (logoUrl != null) {
                                Image logo = Image.getInstance(logoUrl);
                                logo.scaleToFit(60, 60);
                                logo.setAlignment(Element.ALIGN_CENTER);
                                document.add(logo);
                        }
                } catch (Exception e) {
                        System.out.println("Logotipo no encontrado, continuando...");
                }

                Paragraph addressInfo = new Paragraph("RFC: " + conf.getRfc() + "\nDirección: " + conf.getDireccion(),
                                normalFont);
                addressInfo.setAlignment(Element.ALIGN_CENTER);
                document.add(addressInfo);

                document.add(new Paragraph("--------------------------------------------------", boldFont));
                document.add(new Paragraph(op.getNombreOperacion().toUpperCase(), boldFont));
                document.add(new Paragraph("--------------------------------------------------", boldFont));

                document.add(new Paragraph("Saldo de caja anterior: $" + String.format("%.2f", saldoAnterior),
                                new Font(baseFont, 8)));
                document.add(new Paragraph("Cantidad retirada de la caja: $" + String.format("%.2f", op.getCantidad()),
                                new Font(baseFont, 8)));
                document.add(new Paragraph("Nuevo saldo en la caja: $" + String.format("%.2f", saldoNuevo),
                                new Font(baseFont, 8)));
                document.add(new Paragraph("--------------------------------------------------", boldFont));

                String nombreCajero = op.getEmpleado().getNombre() + " " + op.getEmpleado().getApellidoPaterno()
                                + (op.getEmpleado().getApellidoMaterno() != null
                                                ? " " + op.getEmpleado().getApellidoMaterno()
                                                : "");
                document.add(new Paragraph(" (ID: " + op.getEmpleado().getIdEmpleado() + ") Cajero:\n"
                                + nombreCajero.toUpperCase(), normalFont));
                document.add(new Paragraph("--------------------------------------------------", boldFont));
                document.add(new Paragraph("\nFirma del Cajero:\n_____________________________", boldFont));

                document.close();
                return out.toByteArray();
        }

        public byte[] generarCompraPdf(Compra compra) throws Exception {
                ConfiguracionSucursal conf = sucursalService.obtenerConfiguracion();
                Document document = new Document(new Rectangle(160, 690), 5, 5, 10, 10);
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                PdfWriter.getInstance(document, out);
                document.open();

                String fontPath = "C:\\Windows\\Fonts\\Arial.ttf";
                BaseFont baseFont = BaseFont.createFont(fontPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                Font boldFont = new Font(baseFont, 9, Font.BOLD);
                Font normalFont = new Font(baseFont, 8);
                Font codeFont = new Font(baseFont, 6.5f, Font.NORMAL, new BaseColor(100, 116, 139));
                Font smallBold = new Font(baseFont, 7, Font.BOLD);

                Paragraph header = new Paragraph(conf.getNombreComercial().toUpperCase() + "\n", boldFont);
                header.setAlignment(Element.ALIGN_CENTER);
                document.add(header);

                try {
                        java.net.URL logoUrl = getClass().getResource("/logo.png");
                        if (logoUrl != null) {
                                Image logo = Image.getInstance(logoUrl);
                                logo.scaleToFit(60, 60);
                                logo.setAlignment(Element.ALIGN_CENTER);
                                document.add(logo);
                        }
                } catch (Exception e) {
                        System.out.println("Logotipo no encontrado, continuando...");
                }

                Paragraph addressInfo = new Paragraph(
                                "RFC: " + conf.getRfc() + "\nDirección: " + conf.getDireccion() + "\n\n",
                                normalFont);
                addressInfo.setAlignment(Element.ALIGN_CENTER);
                document.add(addressInfo);

                document.add(new Paragraph("--------------------------------------------------\n", boldFont));
                Paragraph tipoOp = new Paragraph("INGRESO DE ALMACÉN & TRAZABILIDAD", boldFont);
                tipoOp.setAlignment(Element.ALIGN_CENTER);
                document.add(tipoOp);
                document.add(new Paragraph("--------------------------------------------------\n", boldFont));

                document.add(new Paragraph("Folio Abastecimiento: #" + compra.getIdCompra(), normalFont));
                document.add(new Paragraph(
                                "Fecha: " + compra.getFechaImpresion().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                                + " " + compra.getHoraImpresion(),
                                normalFont));

                String nombreEmp = "Desconocido";
                if (compra.getEmpleado() != null) {
                        nombreEmp = compra.getEmpleado().getNombre() + " " + compra.getEmpleado().getApellidoPaterno()
                                        + (compra.getEmpleado().getApellidoMaterno() != null
                                                        ? " " + compra.getEmpleado().getApellidoMaterno()
                                                        : "");
                }
                document.add(new Paragraph("Registró: " + nombreEmp.toUpperCase(), normalFont));

                String nombreProv = "Desconocido";
                if (compra.getProveedor() != null) {
                        nombreProv = compra.getProveedor().getNombre() + " "
                                        + compra.getProveedor().getApellidoPaterno()
                                        + (compra.getProveedor().getApellidoMaterno() != null
                                                        ? " " + compra.getProveedor().getApellidoMaterno()
                                                        : "");
                }
                document.add(new Paragraph("Proveedor: " + nombreProv.toUpperCase(), normalFont));
                document.add(new Paragraph("--------------------------------------------------\n", boldFont));

                PdfPTable table = new PdfPTable(3);
                table.setWidthPercentage(100);
                table.setWidths(new float[] { 8f, 16f, 10f });
                table.addCell(getCell("CANT.", smallBold, Element.ALIGN_LEFT));
                table.addCell(getCell("PRODUCTO / LOTE", smallBold, Element.ALIGN_LEFT));
                table.addCell(getCell("SUBTOT", smallBold, Element.ALIGN_RIGHT));

                for (DetalleCompra dt : compra.getDetalles()) {
                        table.addCell(getCell("+" + dt.getCantidad(), normalFont, Element.ALIGN_LEFT));
                        String nombreProd = dt.getProducto() != null ? dt.getProducto().getNombre() : "Producto";
                        if (nombreProd.length() > 22) {
                                nombreProd = nombreProd.substring(0, 22);
                        }
                        String codBarras = (dt.getProducto() != null && dt.getProducto().getCodigoBarras() != null)
                                        ? dt.getProducto().getCodigoBarras()
                                        : "";

                        String loteInfo = (dt.getIdLote() != null) ? "Lote #" + dt.getIdLote() : "Lote s/n";
                        String cadInfo = (dt.getFechaCaducidad() != null)
                                        ? "Cad: " + dt.getFechaCaducidad()
                                                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                        : "Cad: N/D";

                        Paragraph pProd = new Paragraph();
                        pProd.add(new Chunk(nombreProd + "\n", normalFont));
                        pProd.add(new Chunk("Cód: " + codBarras + "\n", codeFont));
                        pProd.add(new Chunk("▶ " + loteInfo + " | " + cadInfo, codeFont));

                        PdfPCell cellProd = new PdfPCell(pProd);
                        cellProd.setBorder(Rectangle.NO_BORDER);
                        cellProd.setHorizontalAlignment(Element.ALIGN_LEFT);
                        table.addCell(cellProd);

                        BigDecimal subtotal = dt.getPrecio().multiply(new BigDecimal(dt.getCantidad()));
                        table.addCell(getCell("$" + subtotal.setScale(2, RoundingMode.DOWN), normalFont,
                                        Element.ALIGN_RIGHT));
                }
                document.add(table);
                document.add(new Paragraph("--------------------------------------------------\n", boldFont));

                Paragraph pTotal = new Paragraph(
                                "INVERSIÓN TOTAL: $" + compra.getTotalCompra().setScale(2, RoundingMode.DOWN),
                                boldFont);
                pTotal.setAlignment(Element.ALIGN_RIGHT);
                document.add(pTotal);

                document.close();
                return out.toByteArray();
        }

        private PdfPCell getCell(String text, Font font, int alignment) {
                PdfPCell cell = new PdfPCell(new Phrase(text, font));
                cell.setBorder(Rectangle.NO_BORDER);
                cell.setHorizontalAlignment(alignment);
                return cell;
        }
}