package com.minisuper.Super.controller;

import com.minisuper.Super.model.Proveedor;
import com.minisuper.Super.repository.ProveedorRepository;
import com.minisuper.Super.service.EmailService;
import com.minisuper.Super.service.TarjetaDigitalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private TarjetaDigitalService tarjetaService;
    @Autowired
    private EmailService emailService;

    // Permitido a Gerente y Encargados (S y N) para registrar abasto en Compras
    @GetMapping
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public List<Proveedor> obtenerTodos() {
        return proveedorRepository.findByEliminadoFalse();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado')")
    public ResponseEntity<Proveedor> obtenerPorId(@PathVariable String id) {
        return proveedorRepository.findById(id)
                .filter(p -> !p.getEliminado())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> crear(@RequestBody Proveedor proveedor) {
        try {
            if (proveedor.getNombre() == null || proveedor.getNombre().trim().isEmpty() ||
                    proveedor.getApellidoPaterno() == null || proveedor.getApellidoPaterno().trim().isEmpty() ||
                    proveedor.getNumeroTelefono() == null || proveedor.getNumeroTelefono().trim().isEmpty() ||
                    proveedor.getCorreo() == null || proveedor.getCorreo().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body("Todos los campos obligatorios deben estar llenos y no contener solo espacios.");
            }

            proveedor.setNombre(proveedor.getNombre().trim());
            proveedor.setApellidoPaterno(proveedor.getApellidoPaterno().trim());
            if (proveedor.getApellidoMaterno() != null) {
                proveedor.setApellidoMaterno(proveedor.getApellidoMaterno().trim());
            }
            proveedor.setNumeroTelefono(proveedor.getNumeroTelefono().trim());
            proveedor.setCorreo(proveedor.getCorreo().trim().toLowerCase());

            Optional<Proveedor> provExistente = proveedorRepository.findByCorreo(proveedor.getCorreo());

            if (provExistente.isPresent()) {
                Proveedor recuperado = provExistente.get();
                if (recuperado.getEliminado() != null && recuperado.getEliminado()) {
                    recuperado.setEliminado(false);
                    recuperado.setNombre(proveedor.getNombre());
                    recuperado.setApellidoPaterno(proveedor.getApellidoPaterno());
                    recuperado.setApellidoMaterno(proveedor.getApellidoMaterno());
                    recuperado.setNumeroTelefono(proveedor.getNumeroTelefono());

                    Proveedor provGuardado = proveedorRepository.save(recuperado);
                    enviarCorreoBienvenida(provGuardado);
                    return ResponseEntity.ok(provGuardado);
                } else {
                    return ResponseEntity.badRequest().body("El correo ya está registrado en un proveedor activo.");
                }
            }
            proveedor.setEliminado(false);
            proveedor.setIdProveedor(UUID.randomUUID().toString());
            Proveedor provGuardado = proveedorRepository.save(proveedor);
            enviarCorreoBienvenida(provGuardado);
            return ResponseEntity.ok(provGuardado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al registrar proveedor: " + e.getMessage());
        }
    }

    private void enviarCorreoBienvenida(Proveedor provGuardado) {
        if (provGuardado.getCorreo() != null && !provGuardado.getCorreo().isEmpty()) {
            try {
                String pseudoUid = provGuardado.getIdProveedor().length() > 8
                        ? provGuardado.getIdProveedor().substring(0, 8)
                        : provGuardado.getIdProveedor();
                String apellidos = provGuardado.getApellidoPaterno()
                        + (provGuardado.getApellidoMaterno() != null && !provGuardado.getApellidoMaterno().isEmpty()
                                ? " " + provGuardado.getApellidoMaterno()
                                : "");
                String nombreCompleto = provGuardado.getNombre() + " " + apellidos;

                byte[] tarjetaPng = tarjetaService.generarTarjeta(
                        pseudoUid, provGuardado.getNombre(),
                        apellidos, "Socio Comercial (Proveedor)");
                emailService.enviarBienvenidaProveedor(provGuardado.getCorreo(), nombreCompleto,
                        provGuardado.getIdProveedor(), tarjetaPng);
            } catch (Exception e) {
                System.err.println("Error enviando correo de bienvenida a proveedor: " + e.getMessage());
            }
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> actualizar(@PathVariable String id, @RequestBody Proveedor detalles) {
        try {
            if (detalles.getNombre() == null || detalles.getNombre().trim().isEmpty() ||
                    detalles.getApellidoPaterno() == null || detalles.getApellidoPaterno().trim().isEmpty() ||
                    detalles.getNumeroTelefono() == null || detalles.getNumeroTelefono().trim().isEmpty() ||
                    detalles.getCorreo() == null || detalles.getCorreo().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body("Todos los campos obligatorios deben estar llenos y no contener solo espacios.");
            }

            detalles.setNombre(detalles.getNombre().trim());
            detalles.setApellidoPaterno(detalles.getApellidoPaterno().trim());
            if (detalles.getApellidoMaterno() != null) {
                detalles.setApellidoMaterno(detalles.getApellidoMaterno().trim());
            }
            detalles.setNumeroTelefono(detalles.getNumeroTelefono().trim());
            detalles.setCorreo(detalles.getCorreo().trim().toLowerCase());

            return proveedorRepository.findById(id).map(proveedor -> {
                String correoAnterior = proveedor.getCorreo();
                boolean correoCambio = !correoAnterior.equalsIgnoreCase(detalles.getCorreo());

                proveedor.setNombre(detalles.getNombre());
                proveedor.setApellidoPaterno(detalles.getApellidoPaterno());
                proveedor.setApellidoMaterno(detalles.getApellidoMaterno());
                proveedor.setNumeroTelefono(detalles.getNumeroTelefono());
                proveedor.setCorreo(detalles.getCorreo());

                Proveedor provGuardado = proveedorRepository.save(proveedor);

                if (correoCambio) {
                    try {
                        String apellidos = provGuardado.getApellidoPaterno() +
                                (provGuardado.getApellidoMaterno() != null
                                        && !provGuardado.getApellidoMaterno().isEmpty()
                                                ? " " + provGuardado.getApellidoMaterno()
                                                : "");
                        String nombreCompleto = provGuardado.getNombre() + " " + apellidos;

                        String pseudoUid = provGuardado.getIdProveedor().length() > 8
                                ? provGuardado.getIdProveedor().substring(0, 8)
                                : provGuardado.getIdProveedor();
                        byte[] tarjetaPng = tarjetaService.generarTarjeta(
                                pseudoUid,
                                provGuardado.getNombre(),
                                apellidos,
                                "Socio Comercial (Proveedor)");

                        emailService.enviarAvisoCambioCorreoProveedorViejo(correoAnterior, detalles.getCorreo(),
                                nombreCompleto);
                        emailService.enviarAvisoCambioCorreoProveedorNuevo(detalles.getCorreo(), nombreCompleto,
                                provGuardado.getIdProveedor(), tarjetaPng);
                    } catch (Exception ex) {
                        System.err.println("Error al notificar cambio de correo de proveedor: " + ex.getMessage());
                    }
                }

                return ResponseEntity.ok(provGuardado);
            }).orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al actualizar proveedor: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> eliminar(@PathVariable String id) {
        return proveedorRepository.findById(id).map(proveedor -> {
            proveedor.setEliminado(true);
            proveedorRepository.save(proveedor);
            return ResponseEntity.ok().build();
        }).orElse(ResponseEntity.notFound().build());
    }
}