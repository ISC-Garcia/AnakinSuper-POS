package com.minisuper.Super.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.minisuper.Super.dto.CompraRequestDTO;
import com.minisuper.Super.model.Compra;
import com.minisuper.Super.model.DetalleCompra;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.Lote;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.model.Proveedor;
import com.minisuper.Super.repository.CompraRepository;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.LoteRepository;
import com.minisuper.Super.repository.ProductoRepository;
import com.minisuper.Super.repository.ProveedorRepository;

@Service
public class CompraService {

        @Autowired
        private CompraRepository compraRepository;
        @Autowired
        private ProductoRepository productoRepository;
        @Autowired
        private ProveedorRepository proveedorRepository;
        @Autowired
        private EmpleadoRepository empleadoRepository;
        @Autowired
        private LoteRepository loteRepository;
        @Autowired
        private EmailService emailService;

        @Transactional(rollbackFor = Exception.class)
        public Compra procesarCompra(CompraRequestDTO request) throws Exception {
                if (request.getItems() == null || request.getItems().isEmpty()) {
                        throw new Exception("La lista de productos de la compra no puede estar vacía.");
                }

                Proveedor proveedor = proveedorRepository.findById(request.getIdProveedor())
                                .orElseThrow(() -> new Exception("Proveedor no encontrado"));
                Empleado empleado = empleadoRepository.findById(request.getIdEmpleado())
                                .orElseThrow(() -> new Exception("Empleado no encontrado"));

                Compra compra = new Compra();
                compra.setProveedor(proveedor);
                compra.setEmpleado(empleado);
                compra.setFechaImpresion(LocalDate.now());
                compra.setHoraImpresion(LocalTime.now());
                compra.setNotas(request.getNotas() != null ? request.getNotas().trim() : "");
                compra.setDetalles(new ArrayList<>());

                Compra compraGuardada = compraRepository.save(compra);
                BigDecimal totalCompra = BigDecimal.ZERO;

                for (CompraRequestDTO.ItemCompraDTO item : request.getItems()) {
                        if (item.getPrecioCompra() == null || item.getPrecioCompra().compareTo(BigDecimal.ZERO) <= 0) {
                                throw new Exception("El precio de compra para el producto con código "
                                                + item.getCodigoBarras() + " debe ser estrictamente mayor a 0.");
                        }

                        if (item.getCantidad() == null || item.getCantidad() <= 0) {
                                throw new Exception("La cantidad para el producto con código " + item.getCodigoBarras()
                                                + " debe ser mayor a 0.");
                        }

                        if (item.getFechaCaducidad() == null || !item.getFechaCaducidad().isAfter(LocalDate.now())) {
                                throw new Exception("La fecha de caducidad para el producto con código "
                                                + item.getCodigoBarras() + " debe ser posterior al día de hoy.");
                        }

                        Producto producto = productoRepository.findByCodigoBarras(item.getCodigoBarras())
                                        .orElseThrow(() -> new Exception(
                                                        "Producto no encontrado: " + item.getCodigoBarras()));

                        BigDecimal precioCompra = item.getPrecioCompra();
                        BigDecimal precioInvitado = precioCompra.multiply(new BigDecimal("1.25")).setScale(2,
                                        RoundingMode.HALF_UP);
                        BigDecimal precioEmpleado = precioInvitado.multiply(new BigDecimal("0.95")).setScale(2,
                                        RoundingMode.HALF_UP);
                        BigDecimal margenGanancia = precioInvitado.subtract(precioCompra);

                        producto.setPrecioInvitado(precioInvitado);
                        producto.setPrecioEmpleado(precioEmpleado);
                        producto.setCostoUltimaCompra(precioCompra);
                        producto.setMargenGanancia(margenGanancia);
                        productoRepository.save(producto);

                        Lote nuevoLote = new Lote();
                        nuevoLote.setProducto(producto);
                        nuevoLote.setCantidadActual(item.getCantidad());
                        nuevoLote.setFechaCaducidad(item.getFechaCaducidad());
                        Lote loteGuardado = loteRepository.save(nuevoLote);

                        DetalleCompra detalle = new DetalleCompra();
                        detalle.setCompra(compraGuardada);
                        detalle.setProducto(producto);
                        detalle.setCantidad(item.getCantidad());
                        detalle.setPrecio(precioCompra);
                        detalle.setIdLote(loteGuardado.getIdLote());
                        detalle.setFechaCaducidad(item.getFechaCaducidad());

                        BigDecimal subtotal = precioCompra.multiply(BigDecimal.valueOf(item.getCantidad()));
                        totalCompra = totalCompra.add(subtotal);
                        compraGuardada.getDetalles().add(detalle);
                }

                compraGuardada.setTotalCompra(totalCompra);
                Compra compraFinalizada = compraRepository.save(compraGuardada);

                if (compraFinalizada.getNotas() != null && !compraFinalizada.getNotas().trim().isEmpty()) {
                        try {
                                emailService.enviarOrdenCompraProveedor(compraFinalizada);
                        } catch (Exception e) {
                                System.err.println("Advertencia: No se pudo enviar el correo formal al proveedor: "
                                                + e.getMessage());
                        }
                }

                return compraFinalizada;
        }

        public Compra enriquecerDetallesConLotes(Compra compra) {
                if (compra == null || compra.getDetalles() == null) {
                        return compra;
                }

                for (DetalleCompra dt : compra.getDetalles()) {
                        if (dt.getIdLote() == null && dt.getProducto() != null) {
                                List<Lote> lotes = loteRepository
                                                .findLotesDisponiblesByProducto(dt.getProducto().getIdProducto());
                                if (!lotes.isEmpty()) {
                                        Lote candidato = lotes.get(lotes.size() - 1);
                                        dt.setIdLote(candidato.getIdLote());
                                        dt.setFechaCaducidad(candidato.getFechaCaducidad());
                                }
                        }
                }
                return compra;
        }
}