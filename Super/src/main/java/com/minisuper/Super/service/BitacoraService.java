package com.minisuper.Super.service;

import com.minisuper.Super.model.BitacoraAuditoria;
import com.minisuper.Super.repository.BitacoraAuditoriaRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BitacoraService {

    @Autowired
    private BitacoraAuditoriaRepository bitacoraRepository;

    public List<BitacoraAuditoria> consultarLogs(LocalDate inicio, LocalDate fin, String modulo, String accion,
            Integer idEmpleado, String busqueda) {
        LocalDateTime fInicio = inicio.atStartOfDay();
        LocalDateTime fFin = fin.atTime(LocalTime.MAX);

        List<BitacoraAuditoria> lista = bitacoraRepository.filtrarAuditoria(fInicio, fFin, modulo, accion, idEmpleado);

        if (busqueda != null && !busqueda.trim().isEmpty()) {
            String b = busqueda.trim().toLowerCase();
            lista = lista.stream().filter(
                    log -> (log.getNombreEmpleado() != null && log.getNombreEmpleado().toLowerCase().contains(b)) ||
                            (log.getDetalles() != null && log.getDetalles().toLowerCase().contains(b)) ||
                            (log.getDireccionIp() != null && log.getDireccionIp().contains(b)) ||
                            String.valueOf(log.getIdAuditoria()).contains(b) ||
                            String.valueOf(log.getIdEmpleado()).contains(b))
                    .collect(Collectors.toList());
        }

        return lista;
    }

    public byte[] exportarLogsAExcel(List<BitacoraAuditoria> logs) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Trazabilidad y Auditoria");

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
                "ID Log", "Fecha y Hora", "ID Empleado", "Colaborador", "Rol",
                "Módulo", "Acción Ejecutada", "Detalles de la Operación", "Dirección IP"
        };

        for (int i = 0; i < columns.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        for (BitacoraAuditoria b : logs) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(b.getIdAuditoria());
            row.createCell(1).setCellValue(b.getFechaHora().toString().replace("T", " "));
            row.createCell(2).setCellValue(b.getIdEmpleado());
            row.createCell(3).setCellValue(b.getNombreEmpleado() != null ? b.getNombreEmpleado() : "Desconocido");
            row.createCell(4).setCellValue(b.getRol() != null ? b.getRol() : "General");
            row.createCell(5).setCellValue(b.getModulo());
            row.createCell(6).setCellValue(b.getAccion());
            row.createCell(7).setCellValue(b.getDetalles() != null ? b.getDetalles() : "");
            row.createCell(8).setCellValue(b.getDireccionIp() != null ? b.getDireccionIp() : "127.0.0.1");
        }

        for (int i = 0; i < columns.length; i++) {
            sheet.autoSizeColumn(i);
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        workbook.write(out);
        workbook.close();
        return out.toByteArray();
    }
}