package com.minisuper.Super.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.dto.LoteDTO;
import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.model.Lote;
import com.minisuper.Super.model.Producto;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.LoteRepository;
import com.minisuper.Super.repository.ProductoRepository;
import com.minisuper.Super.security.Auditable;
import com.minisuper.Super.service.PdfService;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    @Autowired
    private ProductoRepository productoRepository;
    @Autowired
    private LoteRepository loteRepository;
    @Autowired
    private EmpleadoRepository empleadoRepository;
    @Autowired
    private PdfService pdfService;

    // Permitido a todos los colaboradores para el catálogo del POS y módulo de
    // almacén
    @GetMapping
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public List<Producto> obtenerTodos() {
        return productoRepository.findByEliminadoFalse();
    }

    // Permitido a cajeros para escaneo por lector de código de barras
    @GetMapping("/codigo/{codigoBarras}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<Producto> buscarPorCodigo(@PathVariable String codigoBarras) {
        return productoRepository.findByCodigoBarras(codigoBarras)
                .filter(p -> !p.getEliminado())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Permitido en caja para consultar existencias y caducidad de lotes
    @GetMapping("/{id}/lotes")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<List<Lote>> obtenerLotesDeProducto(@PathVariable Integer id) {
        return ResponseEntity.ok(loteRepository.findLotesDisponiblesByProducto(id));
    }

    @Auditable(modulo = "PRODUCTOS", accion = "CREAR_PRODUCTO")
    @PostMapping
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<?> crearProducto(@RequestBody Producto producto) {
        if (producto.getNombre() == null || producto.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El nombre del producto no puede estar vacío o contener solo espacios.");
        }
        if (producto.getCodigoBarras() == null || producto.getCodigoBarras().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El código de barras no puede estar vacío o contener solo espacios.");
        }
        if (producto.getPrecioInvitado() == null || producto.getPrecioInvitado().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest().body("El precio público debe ser mayor a 0.");
        }

        producto.setNombre(producto.getNombre().trim());
        producto.setCodigoBarras(producto.getCodigoBarras().trim());
        if (producto.getCategoria() != null) {
            producto.setCategoria(producto.getCategoria().trim());
        }
        if (producto.getTasaIva() == null) {
            producto.setTasaIva(new BigDecimal("0.16"));
        }

        Character flagReceta = (producto.getReceta() != null) ? Character.toUpperCase(producto.getReceta()) : 'N';
        producto.setReceta(flagReceta);

        if (!"Farmacia".equalsIgnoreCase(producto.getCategoria())) {
            producto.setSubcategoriaMedica(null);
        } else if (producto.getSubcategoriaMedica() != null) {
            producto.setSubcategoriaMedica(producto.getSubcategoriaMedica().trim());
        }

        Optional<Producto> prodExistente = productoRepository.findByCodigoBarras(producto.getCodigoBarras());

        if (prodExistente.isPresent()) {
            Producto recuperado = prodExistente.get();
            if (recuperado.getEliminado() != null && recuperado.getEliminado()) {
                recuperado.setEliminado(false);
                recuperado.setNombre(producto.getNombre());
                recuperado.setConcentracionProducto(producto.getConcentracionProducto());
                recuperado.setTipoPresentacion(producto.getTipoPresentacion());
                recuperado.setCategoria(producto.getCategoria());
                recuperado.setPrecioInvitado(producto.getPrecioInvitado());
                recuperado.setPrecioEmpleado(producto.getPrecioEmpleado());
                recuperado.setTasaIva(producto.getTasaIva());
                recuperado.setReceta(producto.getReceta());
                recuperado.setSubcategoriaMedica(producto.getSubcategoriaMedica());
                return ResponseEntity.ok(productoRepository.save(recuperado));
            } else {
                return ResponseEntity.badRequest().body("El código de barras ya está registrado.");
            }
        }
        producto.setEliminado(false);
        producto.setStock(0);
        return ResponseEntity.ok(productoRepository.save(producto));
    }

    @Auditable(modulo = "PRODUCTOS", accion = "MODIFICAR_PRECIO_PRODUCTO")
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<?> actualizarProducto(@PathVariable Integer id, @RequestBody Producto detalles) {
        if (detalles.getNombre() == null || detalles.getNombre().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El nombre del producto no puede estar vacío o contener solo espacios.");
        }
        if (detalles.getCodigoBarras() == null || detalles.getCodigoBarras().trim().isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El código de barras no puede estar vacío o contener solo espacios.");
        }
        if (detalles.getPrecioInvitado() == null || detalles.getPrecioInvitado().compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest().body("El precio público debe ser mayor a 0.");
        }

        return productoRepository.findById(id)
                .map(producto -> {
                    producto.setNombre(detalles.getNombre().trim());
                    producto.setCodigoBarras(detalles.getCodigoBarras().trim());
                    producto.setConcentracionProducto(detalles.getConcentracionProducto());
                    producto.setTipoPresentacion(detalles.getTipoPresentacion());
                    producto.setCategoria(
                            detalles.getCategoria() != null ? detalles.getCategoria().trim() : producto.getCategoria());
                    producto.setPrecioInvitado(detalles.getPrecioInvitado());
                    producto.setPrecioEmpleado(detalles.getPrecioEmpleado());
                    if (detalles.getTasaIva() != null) {
                        producto.setTasaIva(detalles.getTasaIva());
                    }

                    Character flagReceta = (detalles.getReceta() != null) ? Character.toUpperCase(detalles.getReceta())
                            : 'N';
                    producto.setReceta(flagReceta);

                    if ("Farmacia".equalsIgnoreCase(producto.getCategoria())) {
                        producto.setSubcategoriaMedica(
                                detalles.getSubcategoriaMedica() != null ? detalles.getSubcategoriaMedica().trim()
                                        : null);
                    } else {
                        producto.setSubcategoriaMedica(null);
                    }

                    return ResponseEntity.ok(productoRepository.save(producto));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @Auditable(modulo = "PRODUCTOS", accion = "ELIMINAR_PRODUCTO")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<?> eliminarProducto(@PathVariable Integer id) {
        return productoRepository.findById(id)
                .map(producto -> {
                    producto.setEliminado(true);
                    productoRepository.save(producto);
                    return ResponseEntity.ok().build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/bajo-stock")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<List<Producto>> obtenerBajoStock() {
        return ResponseEntity.ok(productoRepository.findByStockLessThanEqual(5));
    }

    @GetMapping("/caducidad")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<List<Producto>> obtenerProximosACaducar() {
        return ResponseEntity.ok(productoRepository.findProductosProximosACaducar(LocalDate.now().plusDays(30)));
    }

    @Auditable(modulo = "INVENTARIO", accion = "AJUSTE_MERMA")
    @PostMapping("/lotes/{idLote}/ajuste")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<?> ajustarInventarioMerma(@PathVariable Integer idLote,
            @RequestBody java.util.Map<String, Object> payload) {
        try {
            Integer cantidadReducir = (Integer) payload.get("cantidadReducir");
            String motivo = (String) payload.get("motivo");

            if (cantidadReducir == null || cantidadReducir <= 0) {
                return ResponseEntity.badRequest().body("Cantidad inválida.");
            }
            if (motivo == null || motivo.trim().length() < 3) {
                return ResponseEntity.badRequest().body(
                        "Debe especificar detalladamente el motivo de la baja (caducidad, daño, robo o consumo interno).");
            }

            Lote lote = loteRepository.findById(idLote)
                    .orElseThrow(() -> new Exception("Lote no encontrado"));

            if (lote.getCantidadActual() < cantidadReducir) {
                return ResponseEntity.badRequest().body("No puedes retirar más stock del que existe en el lote.");
            }

            lote.setCantidadActual(lote.getCantidadActual() - cantidadReducir);
            Lote loteActualizado = loteRepository.save(lote);

            return ResponseEntity.ok(loteActualizado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al ajustar inventario: " + e.getMessage());
        }
    }

    @Auditable(modulo = "REPORTES", accion = "GENERAR_PDF_INVENTARIO")
    @GetMapping("/reporte/pdf")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<byte[]> descargarReporteInventarioPdf(
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin,
            @RequestParam(required = false) String categoria,
            @RequestParam(defaultValue = "true") boolean incluirStock) {
        try {
            LocalDate fInicio = (fechaInicio != null && !fechaInicio.trim().isEmpty())
                    ? LocalDate.parse(fechaInicio.trim())
                    : null;
            LocalDate fFin = (fechaFin != null && !fechaFin.trim().isEmpty()) ? LocalDate.parse(fechaFin.trim()) : null;
            String cat = (categoria != null && !categoria.trim().isEmpty()) ? categoria.trim() : null;

            List<LoteDTO> lotes = productoRepository.findLotesParaReporteInventario(cat, fInicio, fFin);

            Empleado empleado = null;
            try {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getName() != null) {
                    empleado = empleadoRepository.findById(Integer.parseInt(auth.getName())).orElse(null);
                }
            } catch (Exception ignored) {
            }

            byte[] pdfBytes = pdfService.generarReporteInventarioPdf(lotes, incluirStock, empleado);

            String filename = incluirStock ? "Inventario_Valorizado.pdf" : "Conteo_Fisico_Ciego.pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", filename);

            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError().build();
        }
    }
}