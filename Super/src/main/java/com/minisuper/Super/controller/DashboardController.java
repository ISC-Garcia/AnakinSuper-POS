package com.minisuper.Super.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.dto.GananciaItemDTO;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.repository.DetalleTicketRepository;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.ProductoRepository;
import com.minisuper.Super.repository.TicketRepository;
import com.minisuper.Super.service.AnaliticaService;
import com.minisuper.Super.service.ExcelService;
import com.minisuper.Super.service.ReporteFinancieroService;

@RestController
@RequestMapping("/api/dashboard")
@PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
public class DashboardController {

    @Autowired
    private AnaliticaService analiticaService;
    @Autowired
    private ExcelService excelService;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private DetalleTicketRepository detalleTicketRepository;
    @Autowired
    private EmpleadoRepository empleadoRepository;
    @Autowired
    private ReporteFinancieroService reporteFinancieroService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDashboardData(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin) {

        Map<String, Object> data = new HashMap<>();

        LocalDate start = (fechaInicio != null && !fechaInicio.isEmpty()) ? LocalDate.parse(fechaInicio)
                : LocalDate.now();
        LocalDate end = (fechaFin != null && !fechaFin.isEmpty()) ? LocalDate.parse(fechaFin) : LocalDate.now();

        BigDecimal ingresosPeriodo = ticketRepository.sumTotalVentasBetween(start, end);
        data.put("ingresosTotalesHoy", ingresosPeriodo != null ? ingresosPeriodo : BigDecimal.ZERO);

        Long totalTickets = ticketRepository.countTicketsBetween(start, end);
        data.put("ticketsHoy", totalTickets != null ? totalTickets : 0L);

        BigDecimal ticketPromedio = ticketRepository.avgTicketPromedioBetween(start, end);
        data.put("ticketPromedio",
                ticketPromedio != null ? ticketPromedio.setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);

        Integer productosTotalesVendidos = detalleTicketRepository.countTotalProductosVendidosBetween(start, end);
        data.put("productosTotalesVendidos", productosTotalesVendidos != null ? productosTotalesVendidos : 0);

        BigDecimal promedioArticulosPorTicket = BigDecimal.ZERO;
        if (totalTickets != null && totalTickets > 0 && productosTotalesVendidos != null) {
            promedioArticulosPorTicket = BigDecimal.valueOf((double) productosTotalesVendidos / totalTickets)
                    .setScale(1, RoundingMode.HALF_UP);
        }
        data.put("promedioArticulosPorTicket", promedioArticulosPorTicket);

        BigDecimal totalPuntosCanjeados = ticketRepository.sumPuntosCanjeadosBetween(start, end);
        data.put("totalPuntosCanjeados",
                totalPuntosCanjeados != null ? totalPuntosCanjeados.setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO);

        List<GananciaItemDTO> itemsGanancia = reporteFinancieroService.obtenerReporteGanancias(start, end);
        BigDecimal sumVentas = BigDecimal.ZERO;
        BigDecimal sumUtilidad = BigDecimal.ZERO;
        for (GananciaItemDTO it : itemsGanancia) {
            sumVentas = sumVentas.add(it.getTotalVentaLinea());
            sumUtilidad = sumUtilidad.add(it.getUtilidadBruta());
        }
        BigDecimal margenUtilidadBrutaGlobal = BigDecimal.ZERO;
        if (sumVentas.compareTo(BigDecimal.ZERO) > 0) {
            margenUtilidadBrutaGlobal = sumUtilidad.divide(sumVentas, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100")).setScale(2, RoundingMode.HALF_UP);
        }
        data.put("margenUtilidadBrutaGlobal", margenUtilidadBrutaGlobal);
        data.put("utilidadBrutaMonto", sumUtilidad.setScale(2, RoundingMode.HALF_UP));

        data.put("totalProductosCatalogados", productoRepository.count());
        data.put("productosStockCritico", productoRepository.findByStockLessThanEqual(5).size());

        List<Object[]> topResult = detalleTicketRepository.findTopProductosVendidosBetween(start, end,
                PageRequest.of(0, 5));
        List<Map<String, Object>> topProductos = new ArrayList<>();
        for (Object[] row : topResult) {
            Map<String, Object> map = new HashMap<>();
            map.put("name", row[0]);
            map.put("Unidades", row[1]);
            topProductos.add(map);
        }
        data.put("topProductos", topProductos);

        List<Object[]> huesosResult = detalleTicketRepository.findProductosMenorRotacionBetween(start, end,
                PageRequest.of(0, 5));
        List<Map<String, Object>> productosMenorRotacion = new ArrayList<>();
        for (Object[] row : huesosResult) {
            Map<String, Object> map = new HashMap<>();
            map.put("name", row[0]);
            map.put("Unidades", row[1]);
            productosMenorRotacion.add(map);
        }
        data.put("productosMenorRotacion", productosMenorRotacion);

        List<Object[]> rankEmp = detalleTicketRepository.findRankingEmpleadosVentasBetween(start, end,
                PageRequest.of(0, 5));
        List<Map<String, Object>> topEmpleados = new ArrayList<>();
        for (Object[] row : rankEmp) {
            Integer idEmp = (Integer) row[0];
            Empleado emp = empleadoRepository.findById(idEmp).orElse(null);
            String label = emp != null ? emp.getNombre() + " " + emp.getApellidoPaterno() : "Cajero #" + idEmp;
            Map<String, Object> map = new HashMap<>();
            map.put("name", label);
            map.put("Ventas", ((BigDecimal) row[1]).setScale(2, RoundingMode.HALF_UP));
            topEmpleados.add(map);
        }
        data.put("topEmpleados", topEmpleados);

        List<Object[]> catResult = detalleTicketRepository.sumVentasPorCategoriaBetween(start, end);
        List<Map<String, Object>> ventasPorCategoria = new ArrayList<>();
        for (Object[] row : catResult) {
            Map<String, Object> map = new HashMap<>();
            map.put("name", row[0] != null ? row[0] : "General");
            map.put("Total", ((BigDecimal) row[1]).setScale(2, RoundingMode.HALF_UP));
            ventasPorCategoria.add(map);
        }
        data.put("ventasPorCategoria", ventasPorCategoria);

        List<Object[]> horaResult = ticketRepository.sumVentasPorHoraBetween(start, end);
        List<Map<String, Object>> ventasPorHora = new ArrayList<>();
        String horarioPico = "Sin ventas";
        BigDecimal maxVentaHora = BigDecimal.ZERO;

        for (Object[] row : horaResult) {
            Integer horaInt = (Integer) row[0];
            BigDecimal totalHora = ((BigDecimal) row[1]).setScale(2, RoundingMode.HALF_UP);

            Map<String, Object> map = new HashMap<>();
            map.put("hora", String.format("%02d:00", horaInt));
            map.put("Total", totalHora);
            ventasPorHora.add(map);

            if (totalHora.compareTo(maxVentaHora) > 0) {
                maxVentaHora = totalHora;
                horarioPico = String.format("%02d:00 - %02d:00 hrs", horaInt, (horaInt + 1) % 24);
            }
        }
        data.put("ventasPorHora", ventasPorHora);
        data.put("horarioPico", horarioPico);

        List<Object[]> pagosResult = ticketRepository.sumVentasPorMetodoPagoBetween(start, end);
        Map<String, BigDecimal> acumuladorPagos = new LinkedHashMap<>();
        acumuladorPagos.put("Efectivo", BigDecimal.ZERO);
        acumuladorPagos.put("Debito", BigDecimal.ZERO);
        acumuladorPagos.put("Membresia", BigDecimal.ZERO);
        acumuladorPagos.put("Mixto", BigDecimal.ZERO);

        for (Object[] row : pagosResult) {
            if (row[0] != null && row[1] != null) {
                String metodo = row[0].toString();
                BigDecimal totalMetodo = (BigDecimal) row[1];
                if (acumuladorPagos.containsKey(metodo)) {
                    acumuladorPagos.put(metodo, totalMetodo.setScale(2, RoundingMode.HALF_UP));
                }
            }
        }

        List<Map<String, Object>> ingresosPorPago = new ArrayList<>();
        Map<String, String> etiquetasMetodos = Map.of(
                "Efectivo", "Efectivo",
                "Debito", "Tarjeta Débito",
                "Membresia", "Puntos de Lealtad",
                "Mixto", "Cobro Dividido (Mixto)");

        for (Map.Entry<String, BigDecimal> entry : acumuladorPagos.entrySet()) {
            Map<String, Object> map = new HashMap<>();
            map.put("name", etiquetasMetodos.getOrDefault(entry.getKey(), entry.getKey()));
            map.put("Total", entry.getValue());
            ingresosPorPago.add(map);
        }
        data.put("ingresosPorPago", ingresosPorPago);

        return ResponseEntity.ok(data);
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin) {
        try {
            Map<String, Object> data = this.getDashboardData(fechaInicio, fechaFin).getBody();
            byte[] excelBytes = excelService.exportarEstadisticasAExcel(data);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.setContentDispositionFormData("attachment", "Dashboard_Metricas.xlsx");

            return ResponseEntity.ok().headers(headers).body(excelBytes);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/inteligencia")
    public ResponseEntity<Map<String, Object>> getAnaliticaAvanzada() {
        try {
            return ResponseEntity.ok(analiticaService.obtenerAnaliticaAvanzada());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}