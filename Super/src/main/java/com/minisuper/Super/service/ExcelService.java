/// ARCHIVO: src/main/java/com/minisuper/Super/service/ExcelService.java ///
package com.minisuper.Super.service;

import com.minisuper.Super.model.Compra;
import com.minisuper.Super.model.Ticket;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Service
public class ExcelService {

        public byte[] exportarTicketsAExcel(List<Ticket> tickets) throws IOException {
                Workbook workbook = new XSSFWorkbook();
                Sheet sheet = workbook.createSheet("Historial de Ventas");

                CellStyle headerStyle = createHeaderStyle(workbook);
                Row headerRow = sheet.createRow(0);
                String[] columns = { "Folio", "Fecha", "ID Empleado", "ID Cliente", "Tipo de Pago", "Monto Recibido",
                                "Total Venta" };
                for (int i = 0; i < columns.length; i++) {
                        Cell cell = headerRow.createCell(i);
                        cell.setCellValue(columns[i]);
                        cell.setCellStyle(headerStyle);
                }

                int rowNum = 1;
                for (Ticket ticket : tickets) {
                        Row row = sheet.createRow(rowNum++);
                        row.createCell(0).setCellValue(ticket.getIdTicket() != null ? ticket.getIdTicket() : 0);
                        row.createCell(1).setCellValue(
                                        ticket.getFechaImpresion() != null ? ticket.getFechaImpresion().toString()
                                                        : "N/A");
                        row.createCell(2).setCellValue(ticket.getIdEmpleado() != null ? ticket.getIdEmpleado() : 0);
                        row.createCell(3).setCellValue(ticket.getIdCliente() != null ? ticket.getIdCliente() : "N/A");
                        row.createCell(4).setCellValue(ticket.getTipoPago() != null ? ticket.getTipoPago() : "N/A");
                        row.createCell(5)
                                        .setCellValue(ticket.getMontoEntregado() != null
                                                        ? ticket.getMontoEntregado().doubleValue()
                                                        : 0.0);
                        row.createCell(6).setCellValue(
                                        ticket.getTotalVenta() != null ? ticket.getTotalVenta().doubleValue() : 0.0);
                }
                autoSizeColumns(sheet, columns.length);
                return getBytesAndClose(workbook);
        }

        public byte[] exportarComprasAExcel(List<Compra> compras) throws IOException {
                Workbook workbook = new XSSFWorkbook();
                Sheet sheet = workbook.createSheet("Historial de Compras");

                CellStyle headerStyle = createHeaderStyle(workbook);
                Row headerRow = sheet.createRow(0);
                String[] columns = { "Folio Compra", "Fecha", "ID Empleado", "ID Proveedor", "Nombre Proveedor",
                                "Total Inversión" };
                for (int i = 0; i < columns.length; i++) {
                        Cell cell = headerRow.createCell(i);
                        cell.setCellValue(columns[i]);
                        cell.setCellStyle(headerStyle);
                }

                int rowNum = 1;
                for (Compra compra : compras) {
                        Row row = sheet.createRow(rowNum++);
                        row.createCell(0).setCellValue(compra.getIdCompra() != null ? compra.getIdCompra() : 0);
                        row.createCell(1)
                                        .setCellValue(compra.getFechaImpresion() != null
                                                        ? compra.getFechaImpresion().toString()
                                                        : "N/A");
                        row.createCell(2)
                                        .setCellValue(compra.getEmpleado() != null
                                                        && compra.getEmpleado().getIdEmpleado() != null
                                                                        ? compra.getEmpleado().getIdEmpleado()
                                                                        : 0);
                        row.createCell(3)
                                        .setCellValue(compra.getProveedor() != null
                                                        && compra.getProveedor().getIdProveedor() != null
                                                                        ? compra.getProveedor().getIdProveedor()
                                                                        : "N/A");
                        row.createCell(4)
                                        .setCellValue(compra.getProveedor() != null
                                                        && compra.getProveedor().getNombre() != null
                                                                        ? compra.getProveedor().getNombre()
                                                                        : "N/A");
                        row.createCell(5)
                                        .setCellValue(compra.getTotalCompra() != null
                                                        ? compra.getTotalCompra().doubleValue()
                                                        : 0.0);
                }
                autoSizeColumns(sheet, columns.length);
                return getBytesAndClose(workbook);
        }

        public byte[] exportarEstadisticasAExcel(Map<String, Object> data) throws IOException {
                Workbook workbook = new XSSFWorkbook();
                Sheet sheet = workbook.createSheet("Métricas y Estadísticas");
                CellStyle headerStyle = createHeaderStyle(workbook);

                Row row1 = sheet.createRow(0);
                row1.createCell(0).setCellValue("Métrica");
                row1.createCell(1).setCellValue("Valor");
                row1.getCell(0).setCellStyle(headerStyle);
                row1.getCell(1).setCellStyle(headerStyle);

                sheet.createRow(1).createCell(0).setCellValue("Ingresos Totales Hoy");
                sheet.getRow(1).createCell(1)
                                .setCellValue(data.get("ingresosTotalesHoy") != null
                                                ? data.get("ingresosTotalesHoy").toString()
                                                : "0");

                sheet.createRow(2).createCell(0).setCellValue("Tickets Hoy");
                sheet.getRow(2).createCell(1)
                                .setCellValue(data.get("ticketsHoy") != null ? data.get("ticketsHoy").toString() : "0");

                sheet.createRow(3).createCell(0).setCellValue("Total Productos Catalogados");
                sheet.getRow(3).createCell(1).setCellValue(
                                data.get("totalProductosCatalogados") != null
                                                ? data.get("totalProductosCatalogados").toString()
                                                : "0");

                sheet.createRow(4).createCell(0).setCellValue("Productos en Stock Crítico");
                sheet.getRow(4).createCell(1).setCellValue(
                                data.get("productosStockCritico") != null ? data.get("productosStockCritico").toString()
                                                : "0");

                autoSizeColumns(sheet, 2);
                return getBytesAndClose(workbook);
        }

        private CellStyle createHeaderStyle(Workbook workbook) {
                CellStyle style = workbook.createCellStyle();
                Font font = workbook.createFont();
                font.setBold(true);
                style.setFont(font);
                return style;
        }

        private void autoSizeColumns(Sheet sheet, int numColumns) {
                for (int i = 0; i < numColumns; i++) {
                        sheet.autoSizeColumn(i);
                }
        }

        private byte[] getBytesAndClose(Workbook workbook) throws IOException {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                workbook.write(out);
                workbook.close();
                return out.toByteArray();
        }
}