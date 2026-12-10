package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.minisuper.Super.dto.ProveedorSugerenciasDTO;
import com.minisuper.Super.dto.SugerenciaItemDTO;
import com.minisuper.Super.model.DetalleCompra;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.model.Proveedor;
import com.minisuper.Super.repository.DetalleCompraRepository;
import com.minisuper.Super.repository.DetalleTicketRepository;
import com.minisuper.Super.repository.ProductoRepository;
import com.minisuper.Super.repository.ProveedorRepository;

@Service
public class ReabastecimientoService {

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private DetalleTicketRepository detalleTicketRepository;

    @Autowired
    private DetalleCompraRepository detalleCompraRepository;

    @Autowired
    private ProveedorRepository proveedorRepository;

    public List<ProveedorSugerenciasDTO> generarSugerenciasReabastecimiento(int diasCobertura, int diasAnalisis) {
        if (diasCobertura <= 0)
            diasCobertura = 7;
        if (diasAnalisis <= 0)
            diasAnalisis = 30;

        LocalDate fechaInicioAnalisis = LocalDate.now().minusDays(diasAnalisis);

        List<Object[]> ventasHistoricas = detalleTicketRepository
                .sumUnidadesVendidasPorProductoDesde(fechaInicioAnalisis);
        Map<Integer, Double> ventasDiariasMap = new HashMap<>();
        for (Object[] row : ventasHistoricas) {
            Integer idProd = (Integer) row[0];
            Number cant = (Number) row[1];
            double totalVendido = cant != null ? cant.doubleValue() : 0.0;
            double ventaDiaria = totalVendido / (double) diasAnalisis;
            ventasDiariasMap.put(idProd, ventaDiaria);
        }

        List<DetalleCompra> ultimasCompras = detalleCompraRepository.findUltimasComprasPorProducto();
        Map<Integer, DetalleCompra> ultimaCompraPorProducto = new HashMap<>();
        for (DetalleCompra dc : ultimasCompras) {
            if (dc.getProducto() != null) {
                ultimaCompraPorProducto.put(dc.getProducto().getIdProducto(), dc);
            }
        }

        List<Proveedor> listaProveedores = proveedorRepository.findByEliminadoFalse();
        Proveedor proveedorPorDefecto = listaProveedores.isEmpty() ? null : listaProveedores.get(0);

        List<Producto> productos = productoRepository.findByEliminadoFalse();
        Map<String, List<SugerenciaItemDTO>> sugerenciasPorProveedor = new LinkedHashMap<>();
        Map<String, Proveedor> proveedoresMap = new HashMap<>();

        for (Producto prod : productos) {
            double ventaDiaria = ventasDiariasMap.getOrDefault(prod.getIdProducto(), 0.0);
            int stockActual = (prod.getStock() != null) ? Math.max(0, prod.getStock()) : 0;

            double demandaProyectada = ventaDiaria * diasCobertura;
            int sugerenciaNum = (int) Math.ceil(demandaProyectada - stockActual);

            if (stockActual <= 3 && ventaDiaria > 0.0 && sugerenciaNum <= 0) {
                sugerenciaNum = (int) Math.ceil(ventaDiaria * diasCobertura);
            }

            if (sugerenciaNum > 0) {
                DetalleCompra ultimaCompra = ultimaCompraPorProducto.get(prod.getIdProducto());
                Proveedor prov = null;
                BigDecimal costo = prod.getCostoUltimaCompra();

                if (ultimaCompra != null && ultimaCompra.getCompra() != null) {
                    prov = ultimaCompra.getCompra().getProveedor();
                    if (costo == null || costo.compareTo(BigDecimal.ZERO) <= 0) {
                        costo = ultimaCompra.getPrecio();
                    }
                }

                if (prov == null) {
                    prov = proveedorPorDefecto;
                }

                if (costo == null || costo.compareTo(BigDecimal.ZERO) <= 0) {
                    costo = (prod.getPrecioInvitado() != null)
                            ? prod.getPrecioInvitado().multiply(new BigDecimal("0.70")).setScale(2,
                                    RoundingMode.HALF_UP)
                            : new BigDecimal("10.00");
                }

                String idProvKey = (prov != null) ? prov.getIdProveedor() : "SIN_PROVEEDOR";
                if (prov != null) {
                    proveedoresMap.put(idProvKey, prov);
                }

                BigDecimal subtotal = costo.multiply(BigDecimal.valueOf(sugerenciaNum)).setScale(2,
                        RoundingMode.HALF_UP);
                String explicacion = String.format(Locale.US, "Se vende a %.1f pz/día y solo quedan %d en almacén.",
                        ventaDiaria, stockActual);

                SugerenciaItemDTO itemDTO = new SugerenciaItemDTO(
                        prod.getIdProducto(),
                        prod.getNombre()
                                + (prod.getConcentracionProducto() != null ? " " + prod.getConcentracionProducto()
                                        : ""),
                        prod.getCodigoBarras(),
                        prod.getCategoria(),
                        stockActual,
                        BigDecimal.valueOf(ventaDiaria).setScale(1, RoundingMode.HALF_UP).doubleValue(),
                        diasCobertura,
                        sugerenciaNum,
                        costo,
                        subtotal,
                        explicacion);

                sugerenciasPorProveedor.computeIfAbsent(idProvKey, k -> new ArrayList<>()).add(itemDTO);
            }
        }

        List<ProveedorSugerenciasDTO> resultado = new ArrayList<>();
        for (Map.Entry<String, List<SugerenciaItemDTO>> entry : sugerenciasPorProveedor.entrySet()) {
            String idProv = entry.getKey();
            List<SugerenciaItemDTO> items = entry.getValue();

            Proveedor prov = proveedoresMap.get(idProv);
            String nombreProv = "Distribuidor General";
            String tel = "No registrado";
            String correo = "No registrado";

            if (prov != null) {
                String mat = (prov.getApellidoMaterno() != null && !prov.getApellidoMaterno().trim().isEmpty())
                        ? " " + prov.getApellidoMaterno().trim()
                        : "";
                nombreProv = (prov.getNombre() + " " + prov.getApellidoPaterno() + mat).trim();
                tel = prov.getNumeroTelefono() != null ? prov.getNumeroTelefono() : tel;
                correo = prov.getCorreo() != null ? prov.getCorreo() : correo;
            }

            int piezasTotales = items.stream().mapToInt(SugerenciaItemDTO::getCantidadSugerida).sum();
            BigDecimal inversionTotal = items.stream()
                    .map(SugerenciaItemDTO::getSubtotalEstimado)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);

            resultado.add(new ProveedorSugerenciasDTO(
                    idProv,
                    nombreProv,
                    tel,
                    correo,
                    items.size(),
                    piezasTotales,
                    inversionTotal,
                    items));
        }

        resultado.sort((a, b) -> b.getInversionTotalEstimada().compareTo(a.getInversionTotalEstimada()));
        return resultado;
    }
}