package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.minisuper.Super.repository.DetalleTicketRepository;
import com.minisuper.Super.repository.TicketRepository;

@Service
public class AnaliticaService {

    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private DetalleTicketRepository detalleTicketRepository;

    public Map<String, Object> obtenerAnaliticaAvanzada() {
        Map<String, Object> resultado = new HashMap<>();
        List<Map<String, Object>> serieTiempo = calcularSuavizadoExponencial();
        resultado.put("prediccionVentas", serieTiempo);

        BigDecimal prediccionProxima = BigDecimal.ZERO;
        if (!serieTiempo.isEmpty()) {
            Map<String, Object> ultimoPunto = serieTiempo.get(serieTiempo.size() - 1);
            Object predVal = ultimoPunto.get("Tendencia (Modelo)");
            if (predVal instanceof BigDecimal bd) {
                prediccionProxima = bd;
            } else if (predVal != null) {
                prediccionProxima = new BigDecimal(predVal.toString());
            }
        }
        resultado.put("prediccionEstimadaSiguienteTurno", prediccionProxima.setScale(2, RoundingMode.HALF_UP));

        resultado.put("clasificacionABC", calcularClasificacionABCDetallada());
        return resultado;
    }

    private List<Map<String, Object>> calcularSuavizadoExponencial() {
        List<Object[]> ventasDiarias = ticketRepository.findVentasDiariasHistoricas();
        List<Map<String, Object>> serieTiempo = new ArrayList<>();

        if (ventasDiarias == null || ventasDiarias.isEmpty()) {
            return serieTiempo;
        }

        double alpha = 0.3;
        Object valorInicial = ventasDiarias.get(0)[1];
        double prediccionAnterior = (valorInicial != null) ? Double.parseDouble(valorInicial.toString()) : 0.0;

        for (int i = 0; i < ventasDiarias.size(); i++) {
            Object fechaObj = ventasDiarias.get(i)[0];
            Object ventaObj = ventasDiarias.get(i)[1];

            String fecha = (fechaObj != null) ? fechaObj.toString() : "Desconocida";
            double ventaReal = (ventaObj != null) ? Double.parseDouble(ventaObj.toString()) : 0.0;

            double prediccionActual = (alpha * ventaReal) + ((1 - alpha) * prediccionAnterior);

            Map<String, Object> punto = new HashMap<>();
            punto.put("fecha", fecha);
            punto.put("Venta Real", BigDecimal.valueOf(ventaReal).setScale(2, RoundingMode.HALF_UP));
            punto.put("Tendencia (Modelo)", BigDecimal.valueOf(prediccionAnterior).setScale(2, RoundingMode.HALF_UP));
            serieTiempo.add(punto);

            prediccionAnterior = prediccionActual;
        }

        Map<String, Object> proyeccionFutura = new HashMap<>();
        proyeccionFutura.put("fecha", "Próximo Turno");
        proyeccionFutura.put("Venta Real", null);
        proyeccionFutura.put("Tendencia (Modelo)",
                BigDecimal.valueOf(prediccionAnterior).setScale(2, RoundingMode.HALF_UP));
        serieTiempo.add(proyeccionFutura);

        return serieTiempo;
    }

    private Map<String, Object> calcularClasificacionABCDetallada() {
        List<Object[]> ingresos = detalleTicketRepository.findIngresosDetalladosPorProducto();

        if (ingresos == null || ingresos.isEmpty()) {
            Map<String, Object> vacio = new HashMap<>();
            vacio.put("grafica", new ArrayList<>());
            vacio.put("totalAnalizado", 0);
            vacio.put("zonaA", new ArrayList<>());
            vacio.put("zonaB", new ArrayList<>());
            vacio.put("zonaC", new ArrayList<>());
            return vacio;
        }

        double ingresosTotales = ingresos.stream()
                .mapToDouble(obj -> obj[2] != null ? Double.parseDouble(obj[2].toString()) : 0.0)
                .sum();

        if (ingresosTotales <= 0) {
            ingresosTotales = 1.0;
        }

        double ingresoAcumulado = 0;
        List<Map<String, Object>> listaZonaA = new ArrayList<>();
        List<Map<String, Object>> listaZonaB = new ArrayList<>();
        List<Map<String, Object>> listaZonaC = new ArrayList<>();

        for (Object[] obj : ingresos) {
            String producto = obj[0] != null ? obj[0].toString() : "Sin Nombre";
            String categoria = obj[1] != null ? obj[1].toString() : "General";
            double ingresoProducto = obj[2] != null ? Double.parseDouble(obj[2].toString()) : 0.0;

            ingresoAcumulado += ingresoProducto;
            double porcentajeAcumulado = ingresoAcumulado / ingresosTotales;
            double porcentajeAportado = (ingresoProducto / ingresosTotales) * 100.0;

            Map<String, Object> item = new HashMap<>();
            item.put("producto", producto);
            item.put("categoria", categoria);
            item.put("ingresos", BigDecimal.valueOf(ingresoProducto).setScale(2, RoundingMode.HALF_UP));
            item.put("porcentajeAportado", BigDecimal.valueOf(porcentajeAportado).setScale(2, RoundingMode.HALF_UP));

            if (porcentajeAcumulado <= 0.80) {
                item.put("accionSugerida", "Prohibido agotar stock; programar compras automáticas");
                listaZonaA.add(item);
            } else if (porcentajeAcumulado <= 0.95) {
                item.put("accionSugerida", "Monitorear existencias cada quincena");
                listaZonaB.add(item);
            } else {
                item.put("accionSugerida", "Candidatos a liquidación, promociones o descontinuación");
                listaZonaC.add(item);
            }
        }

        List<Map<String, Object>> distribucion = new ArrayList<>();
        distribucion.add(Map.of("name", "Zona A (80% Ingresos)", "value", listaZonaA.size()));
        distribucion.add(Map.of("name", "Zona B (15% Ingresos)", "value", listaZonaB.size()));
        distribucion.add(Map.of("name", "Zona C (5% Rotación Baja)", "value", listaZonaC.size()));

        Map<String, Object> resultadoABC = new HashMap<>();
        resultadoABC.put("grafica", distribucion);
        resultadoABC.put("totalAnalizado", ingresos.size());
        resultadoABC.put("zonaA", listaZonaA);
        resultadoABC.put("zonaB", listaZonaB);
        resultadoABC.put("zonaC", listaZonaC);

        return resultadoABC;
    }
}