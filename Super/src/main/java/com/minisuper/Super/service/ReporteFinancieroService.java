package com.minisuper.Super.service;

import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import com.minisuper.Super.dto.GananciaItemDTO;
import com.minisuper.Super.model.DetalleTicket;
import com.minisuper.Super.repository.DetalleTicketRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReporteFinancieroService {

    @Autowired
    private DetalleTicketRepository detalleTicketRepository;

    public List<GananciaItemDTO> obtenerReporteGanancias(LocalDate inicio, LocalDate fin) {
        List<DetalleTicket> detalles = detalleTicketRepository.findDetallesConTicketBetween(inicio, fin);
        List<GananciaItemDTO> resultado = new ArrayList<>();

        for (DetalleTicket dt : detalles) {
            BigDecimal cantidadBD = BigDecimal.valueOf(dt.getCantidad());
            BigDecimal precioVenta = dt.getPrecio() != null ? dt.getPrecio() : BigDecimal.ZERO;
            BigDecimal descuento = dt.getDescuentoAplicado() != null ? dt.getDescuentoAplicado() : BigDecimal.ZERO;

            BigDecimal subtotalVenta = precioVenta.multiply(cantidadBD).subtract(descuento).setScale(2,
                    RoundingMode.HALF_UP);

            BigDecimal costoUnitario = dt.getCostoCompra() != null ? dt.getCostoCompra()
                    : (dt.getProducto() != null && dt.getProducto().getCostoUltimaCompra() != null
                            ? dt.getProducto().getCostoUltimaCompra()
                            : BigDecimal.ZERO);

            BigDecimal costoTotal = costoUnitario.multiply(cantidadBD).setScale(2, RoundingMode.HALF_UP);
            BigDecimal utilidadBruta = subtotalVenta.subtract(costoTotal).setScale(2, RoundingMode.HALF_UP);

            BigDecimal margenBrutoPorcentaje = BigDecimal.ZERO;
            if (subtotalVenta.compareTo(BigDecimal.ZERO) > 0) {
                margenBrutoPorcentaje = utilidadBruta.divide(subtotalVenta, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
            }

            GananciaItemDTO item = new GananciaItemDTO(
                    dt.getTicket().getFechaImpresion(),
                    dt.getTicket().getIdTicket(),
                    dt.getProducto() != null ? dt.getProducto().getCodigoBarras() : "S/C",
                    dt.getProducto() != null ? dt.getProducto().getNombre() : "Producto",
                    dt.getProducto() != null ? dt.getProducto().getCategoria() : "General",
                    dt.getCantidad(),
                    costoUnitario,
                    precioVenta,
                    subtotalVenta,
                    costoTotal,
                    utilidadBruta,
                    margenBrutoPorcentaje);

            resultado.add(item);
        }

        return resultado;
    }

    public byte[] exportarGananciasAExcel(List<GananciaItemDTO> items, LocalDate inicio, LocalDate fin)
            throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Rentabilidad Bruta");

        CellStyle headerStyle = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        headerStyle.setFont(font);
        headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);

        Row headerRow = sheet.createRow(0);
        String[] columns = {
                "Fecha", "Ticket", "Código", "Producto", "Departamento", "Cant.",
                "Costo U. ($)", "Precio Venta ($)", "Venta Neta ($)", "Costo Total ($)",
                "Utilidad Bruta ($)", "Margen (%)"
        };

        for (int i = 0; i < columns.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        BigDecimal totVenta = BigDecimal.ZERO;
        BigDecimal totCosto = BigDecimal.ZERO;
        BigDecimal totUtilidad = BigDecimal.ZERO;

        for (GananciaItemDTO it : items) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(it.getFecha().toString());
            row.createCell(1).setCellValue(it.getIdTicket());
            row.createCell(2).setCellValue(it.getCodigoBarras());
            row.createCell(3).setCellValue(it.getProducto());
            row.createCell(4).setCellValue(it.getCategoria());
            row.createCell(5).setCellValue(it.getCantidad());
            row.createCell(6).setCellValue(it.getCostoCompra().doubleValue());
            row.createCell(7).setCellValue(it.getPrecioVenta().doubleValue());
            row.createCell(8).setCellValue(it.getTotalVentaLinea().doubleValue());
            row.createCell(9).setCellValue(it.getCostoTotalLinea().doubleValue());
            row.createCell(10).setCellValue(it.getUtilidadBruta().doubleValue());
            row.createCell(11).setCellValue(it.getMargenBrutoPorcentaje().doubleValue());

            totVenta = totVenta.add(it.getTotalVentaLinea());
            totCosto = totCosto.add(it.getCostoTotalLinea());
            totUtilidad = totUtilidad.add(it.getUtilidadBruta());
        }

        Row totRow = sheet.createRow(rowNum);
        CellStyle totStyle = workbook.createCellStyle();
        Font totFont = workbook.createFont();
        totFont.setBold(true);
        totStyle.setFont(totFont);
        totRow.createCell(4).setCellValue("TOTALES:");
        totRow.getCell(4).setCellStyle(totStyle);
        totRow.createCell(8).setCellValue(totVenta.doubleValue());
        totRow.getCell(8).setCellStyle(totStyle);
        totRow.createCell(9).setCellValue(totCosto.doubleValue());
        totRow.getCell(9).setCellStyle(totStyle);
        totRow.createCell(10).setCellValue(totUtilidad.doubleValue());
        totRow.getCell(10).setCellStyle(totStyle);

        for (int i = 0; i < columns.length; i++) {
            sheet.autoSizeColumn(i);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        workbook.close();
        return out.toByteArray();
    }

    public byte[] exportarGananciasAPdf(List<GananciaItemDTO> items, LocalDate inicio, LocalDate fin) throws Exception {
        Document document = new Document(PageSize.LETTER.rotate(), 20, 20, 25, 30);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(document, out);
        document.open();

        BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
        com.itextpdf.text.Font titleFont = new com.itextpdf.text.Font(bf, 14, com.itextpdf.text.Font.BOLD,
                new BaseColor(15, 23, 42));
        com.itextpdf.text.Font metaFont = new com.itextpdf.text.Font(bf, 8, com.itextpdf.text.Font.NORMAL,
                new BaseColor(71, 85, 105));
        com.itextpdf.text.Font thFont = new com.itextpdf.text.Font(bf, 7.5f, com.itextpdf.text.Font.BOLD,
                BaseColor.WHITE);
        com.itextpdf.text.Font tdFont = new com.itextpdf.text.Font(bf, 7.5f, com.itextpdf.text.Font.NORMAL,
                new BaseColor(15, 23, 42));
        com.itextpdf.text.Font tdBold = new com.itextpdf.text.Font(bf, 7.5f, com.itextpdf.text.Font.BOLD,
                new BaseColor(15, 23, 42));

        document.add(new Paragraph("ANAKIN'S SUPER - REPORTE DE UTILIDAD Y RENTABILIDAD BRUTA", titleFont));
        document.add(new Paragraph("Periodo auditado: " + inicio.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) +
                " al " + fin.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " | Generado: " + LocalDate.now(),
                metaFont));
        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(11);
        table.setWidthPercentage(100);
        table.setWidths(new float[] { 9f, 7f, 13f, 22f, 14f, 5f, 9f, 9f, 10f, 10f, 8f });

        String[] headers = { "FECHA", "FOLIO", "CÓDIGO", "PRODUCTO", "DPTO", "CANT", "COSTO U.", "P. VENTA", "VENTA N.",
                "UTILIDAD", "MARGEN" };
        for (String h : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(h, thFont));
            cell.setBackgroundColor(new BaseColor(15, 23, 42));
            cell.setPadding(4);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
        }

        BigDecimal totVenta = BigDecimal.ZERO;
        BigDecimal totCosto = BigDecimal.ZERO;
        BigDecimal totUtilidad = BigDecimal.ZERO;

        for (GananciaItemDTO it : items) {
            totVenta = totVenta.add(it.getTotalVentaLinea());
            totCosto = totCosto.add(it.getCostoTotalLinea());
            totUtilidad = totUtilidad.add(it.getUtilidadBruta());

            table.addCell(createCell(it.getFecha().toString(), tdFont, Element.ALIGN_CENTER));
            table.addCell(createCell("#" + it.getIdTicket(), tdFont, Element.ALIGN_CENTER));
            table.addCell(createCell(it.getCodigoBarras(), tdFont, Element.ALIGN_LEFT));
            table.addCell(createCell(it.getProducto(), tdFont, Element.ALIGN_LEFT));
            table.addCell(createCell(it.getCategoria(), tdFont, Element.ALIGN_LEFT));
            table.addCell(createCell(String.valueOf(it.getCantidad()), tdFont, Element.ALIGN_CENTER));
            table.addCell(createCell("$" + it.getCostoCompra().setScale(2, RoundingMode.HALF_UP), tdFont,
                    Element.ALIGN_RIGHT));
            table.addCell(createCell("$" + it.getPrecioVenta().setScale(2, RoundingMode.HALF_UP), tdFont,
                    Element.ALIGN_RIGHT));
            table.addCell(createCell("$" + it.getTotalVentaLinea().setScale(2, RoundingMode.HALF_UP), tdFont,
                    Element.ALIGN_RIGHT));
            table.addCell(createCell("$" + it.getUtilidadBruta().setScale(2, RoundingMode.HALF_UP), tdBold,
                    Element.ALIGN_RIGHT));
            table.addCell(createCell(it.getMargenBrutoPorcentaje() + "%", tdBold, Element.ALIGN_RIGHT));
        }

        document.add(table);

        BigDecimal margenGlobal = BigDecimal.ZERO;
        if (totVenta.compareTo(BigDecimal.ZERO) > 0) {
            margenGlobal = totUtilidad.divide(totVenta, 4, RoundingMode.HALF_UP).multiply(new BigDecimal("100"))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        document.add(new Paragraph(" "));
        Paragraph summary = new Paragraph(
                "TOTAL VENTA NETA: $" + totVenta.setScale(2, RoundingMode.HALF_UP) +
                        "  |  COSTO DE LO VENDIDO: $" + totCosto.setScale(2, RoundingMode.HALF_UP) +
                        "  |  UTILIDAD BRUTA: $" + totUtilidad.setScale(2, RoundingMode.HALF_UP) +
                        "  |  MARGEN BRUTO GLOBAL: " + margenGlobal + "%",
                new com.itextpdf.text.Font(bf, 9, com.itextpdf.text.Font.BOLD, new BaseColor(5, 150, 105)));
        summary.setAlignment(Element.ALIGN_RIGHT);
        document.add(summary);

        document.close();
        return out.toByteArray();
    }

    private PdfPCell createCell(String text, com.itextpdf.text.Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setPadding(3);
        c.setHorizontalAlignment(align);
        c.setBorderColor(new BaseColor(226, 232, 240));
        return c;
    }
}