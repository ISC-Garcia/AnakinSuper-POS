package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minisuper.Super.dto.VentaRequestDTO;
import com.minisuper.Super.model.Cliente;
import com.minisuper.Super.model.DetalleTicket;
import com.minisuper.Super.model.Lote;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.model.Ticket;
import com.minisuper.Super.repository.ClienteRepository;
import com.minisuper.Super.repository.LoteRepository;
import com.minisuper.Super.repository.OperacionCajaRepository;
import com.minisuper.Super.repository.ProductoRepository;
import com.minisuper.Super.repository.TicketRepository;

@Service
public class VentaService {

    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private TicketRepository ticketRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private LoteRepository loteRepository;
    @Autowired
    private OperacionCajaRepository operacionCajaRepository;

    @Transactional(rollbackFor = Exception.class)
    public Ticket procesarVenta(VentaRequestDTO request) throws Exception {

        // Validar cierre de caja pendiente de jornadas anteriores
        List<LocalDate> fechasConVenta = ticketRepository
                .findFechasAnterioresConVentasEfectivo(request.getIdEmpleado());
        for (LocalDate fechaVenta : fechasConVenta) {
            Long cierres = operacionCajaRepository.countCierresPorEmpleadoYFecha(request.getIdEmpleado(), fechaVenta);
            if (cierres == 0) {
                throw new Exception("BLOQUEO DE TURNO: Tiene un corte de caja pendiente de la jornada del " + fechaVenta
                        + ". Por normativa contable debe realizar el corte antes de registrar nuevas ventas.");
            }
        }

        Ticket ticket = new Ticket();
        ticket.setIdEmpleado(request.getIdEmpleado());
        ticket.setTipoPago(request.getTipoPago());
        ticket.setMontoEntregado(request.getMontoEntregado());
        ticket.setFechaImpresion(LocalDate.now());
        ticket.setHoraImpresion(LocalTime.now());
        ticket.setDetalles(new ArrayList<>());

        Cliente cliente = null;
        if (request.getIdCliente() != null) {
            cliente = clienteRepository.findById(request.getIdCliente())
                    .orElseThrow(() -> new Exception("Cliente no encontrado."));
            ticket.setIdCliente(cliente.getIdCliente());
        } else {
            ticket.setIdCliente("1");
        }

        BigDecimal totalVenta = BigDecimal.ZERO;
        BigDecimal descuentoTotal = BigDecimal.ZERO;
        boolean esLunes = LocalDateTime.now().getDayOfWeek() == DayOfWeek.MONDAY;

        for (VentaRequestDTO.ItemCarritoDTO item : request.getItems()) {
            Producto producto = productoRepository.findByCodigoBarras(item.getCodigoBarras())
                    .orElseThrow(() -> new Exception("Producto no encontrado: " + item.getCodigoBarras()));

            List<Lote> lotesDisponibles = loteRepository.findLotesDisponiblesByProducto(producto.getIdProducto());
            int cantidadRestante = item.getCantidad();
            int totalStockDisponible = lotesDisponibles.stream().mapToInt(Lote::getCantidadActual).sum();

            if (totalStockDisponible < cantidadRestante) {
                throw new Exception("Stock insuficiente para: " + producto.getNombre() + ". Stock real en lotes: "
                        + totalStockDisponible);
            }

            for (Lote lote : lotesDisponibles) {
                if (cantidadRestante <= 0)
                    break;

                if (lote.getFechaCaducidad() != null && lote.getFechaCaducidad().isBefore(LocalDate.now())) {
                    throw new Exception("ALERTA: El producto " + producto.getNombre() + " (Lote " + lote.getIdLote()
                            + ") está caducado.");
                }

                if (lote.getCantidadActual() >= cantidadRestante) {
                    lote.setCantidadActual(lote.getCantidadActual() - cantidadRestante);
                    cantidadRestante = 0;
                } else {
                    cantidadRestante -= lote.getCantidadActual();
                    lote.setCantidadActual(0);
                }
                loteRepository.save(lote);
            }

            BigDecimal cantidadBD = BigDecimal.valueOf(item.getCantidad());
            BigDecimal precioRecibido = item.getPrecio();
            BigDecimal subtotalTeorico = precioRecibido.multiply(cantidadBD);
            BigDecimal descuentoItem = BigDecimal.ZERO;

            if (esLunes && precioRecibido.compareTo(producto.getPrecioInvitado()) == 0) {
                descuentoItem = subtotalTeorico.multiply(new BigDecimal("0.15")).setScale(2, RoundingMode.HALF_UP);
            }

            BigDecimal subtotalFinal = subtotalTeorico.subtract(descuentoItem).setScale(2, RoundingMode.HALF_UP);

            totalVenta = totalVenta.add(subtotalFinal);
            descuentoTotal = descuentoTotal.add(descuentoItem);

            BigDecimal tasaAplicada = producto.getTasaIva() != null ? producto.getTasaIva() : new BigDecimal("0.16");
            BigDecimal costoAplicado = producto.getCostoUltimaCompra() != null ? producto.getCostoUltimaCompra()
                    : BigDecimal.ZERO;

            DetalleTicket detalle = new DetalleTicket();
            detalle.setTicket(ticket);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecio(precioRecibido);
            detalle.setDescuentoAplicado(descuentoItem);
            detalle.setTasaIva(tasaAplicada);
            detalle.setCostoCompra(costoAplicado);
            detalle.setSubtotal(subtotalFinal);

            ticket.getDetalles().add(detalle);
        }

        totalVenta = totalVenta.setScale(2, RoundingMode.HALF_UP);
        descuentoTotal = descuentoTotal.setScale(2, RoundingMode.HALF_UP);

        BigDecimal pEfectivo = request.getPagoEfectivo() != null
                ? request.getPagoEfectivo().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal pDebito = request.getPagoDebito() != null ? request.getPagoDebito().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal pPuntos = request.getPagoPuntos() != null ? request.getPagoPuntos().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal sumaPagos = pEfectivo.add(pDebito).add(pPuntos).setScale(2, RoundingMode.HALF_UP);

        if (sumaPagos.subtract(totalVenta).abs().compareTo(new BigDecimal("0.01")) > 0) {
            throw new Exception("La suma de los pagos ($" + sumaPagos + ") no coincide con el total de la venta ($"
                    + totalVenta + ").");
        }

        ticket.setPagoEfectivo(pEfectivo);
        ticket.setPagoDebito(pDebito);
        ticket.setPagoPuntos(pPuntos);

        if (pEfectivo.compareTo(totalVenta) == 0)
            ticket.setTipoPago("Efectivo");
        else if (pDebito.compareTo(totalVenta) == 0)
            ticket.setTipoPago("Debito");
        else if (pPuntos.compareTo(totalVenta) == 0)
            ticket.setTipoPago("Membresia");
        else
            ticket.setTipoPago("Mixto");

        if (cliente != null) {
            if (pPuntos.compareTo(BigDecimal.ZERO) > 0) {
                if (cliente.getPuntos().compareTo(pPuntos) < 0) {
                    throw new Exception("Puntos insuficientes. El cliente solo tiene " + cliente.getPuntos());
                }
                cliente.setPuntos(cliente.getPuntos().subtract(pPuntos));
            }

            BigDecimal portionEarningPoints = totalVenta.subtract(pPuntos);
            if (portionEarningPoints.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal puntosGanados = portionEarningPoints.multiply(new BigDecimal("0.01")).setScale(2,
                        RoundingMode.DOWN);
                cliente.setPuntos(cliente.getPuntos().add(puntosGanados));
            }
            clienteRepository.save(cliente);
        }

        ticket.setTotalVenta(totalVenta);
        ticket.setDescuentoTotal(descuentoTotal);

        return ticketRepository.save(ticket);
    }
}