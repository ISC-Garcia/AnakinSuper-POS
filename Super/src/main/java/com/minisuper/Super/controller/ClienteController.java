package com.minisuper.Super.controller;

import com.minisuper.Super.model.Cliente;
import com.minisuper.Super.repository.ClienteRepository;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.service.TarjetaDigitalService;
import com.minisuper.Super.service.EmailService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    @Autowired
    private EmpleadoRepository empleadoRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private TarjetaDigitalService tarjetaService;
    @Autowired
    private EmailService emailService;

    // Permitido a todos los colaboradores para desplegar información en Tickets y
    // Punto de Venta
    @GetMapping
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public List<Cliente> obtenerTodos() {
        return clienteRepository.findByEliminadoFalse();
    }

    // Consulta de cliente individual por UUID para tickets y auditoría
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<Cliente> obtenerPorId(@PathVariable String id) {
        return clienteRepository.findById(id)
                .filter(c -> !c.getEliminado())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Permitido a todos los roles para vincular clientes con RFID en mostrador
    @GetMapping("/tarjeta/{uid}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<Cliente> buscarPorTarjeta(@PathVariable String uid) {
        String uidHasheado = encriptarRFID(uid);
        return clienteRepository.findByUidTarjeta(uidHasheado)
                .filter(c -> !c.getEliminado())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> crear(@RequestBody Cliente cliente) {
        try {
            String rfidPlano = validarYLimpiarCliente(cliente);

            if (clienteRepository.existsByNumeroTelefono(cliente.getNumeroTelefono())) {
                return ResponseEntity.badRequest().body("El número de teléfono ya está registrado.");
            }
            if (empleadoRepository.existsByCorreo(cliente.getCorreo())) {
                return ResponseEntity.badRequest().body("El correo ya está en uso por un empleado.");
            }

            Optional<Cliente> cliExistente = clienteRepository.findByCorreo(cliente.getCorreo());
            if (cliExistente.isPresent()) {
                Cliente recuperado = cliExistente.get();
                if (recuperado.getEliminado() != null && recuperado.getEliminado()) {
                    recuperado.setEliminado(false);
                    recuperado.setNombre(cliente.getNombre());
                    recuperado.setApellidoPaterno(cliente.getApellidoPaterno());
                    recuperado.setApellidoMaterno(cliente.getApellidoMaterno());
                    recuperado.setNumeroTelefono(cliente.getNumeroTelefono());
                    recuperado.setUidTarjeta(cliente.getUidTarjeta());

                    Cliente cliGuardado = clienteRepository.save(recuperado);
                    enviarCorreo(cliGuardado, rfidPlano);
                    return ResponseEntity.ok(cliGuardado);
                } else {
                    return ResponseEntity.badRequest().body("El correo ya está registrado en un cliente activo.");
                }
            }

            cliente.setEliminado(false);
            cliente.setIdCliente(java.util.UUID.randomUUID().toString());
            Cliente cliGuardado = clienteRepository.save(cliente);
            enviarCorreo(cliGuardado, rfidPlano);
            return ResponseEntity.ok(cliGuardado);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al registrar cliente: " + e.getMessage());
        }
    }

    private void enviarCorreo(Cliente cliGuardado, String rfidPlano) throws Exception {
        if (cliGuardado.getCorreo() != null && !cliGuardado.getCorreo().isEmpty()) {
            String apellidos = cliGuardado.getApellidoPaterno()
                    + (cliGuardado.getApellidoMaterno() != null && !cliGuardado.getApellidoMaterno().isEmpty()
                            ? " " + cliGuardado.getApellidoMaterno()
                            : "");
            String nombreCompleto = cliGuardado.getNombre() + " " + apellidos;

            byte[] tarjetaPng = tarjetaService.generarTarjeta(
                    rfidPlano, cliGuardado.getNombre(),
                    apellidos, "Cliente Frecuente");
            emailService.enviarBienvenidaCliente(cliGuardado.getCorreo(), nombreCompleto, tarjetaPng);
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> actualizar(@PathVariable String id, @RequestBody Cliente detalles) {
        try {
            if (detalles.getNombre() == null || detalles.getNombre().trim().isEmpty()) {
                throw new Exception("Los nombres son obligatorios.");
            }
            detalles.setNombre(detalles.getNombre().trim());
            detalles.setApellidoPaterno(detalles.getApellidoPaterno().trim());
            if (detalles.getApellidoMaterno() != null)
                detalles.setApellidoMaterno(detalles.getApellidoMaterno().trim());
            detalles.setCorreo(detalles.getCorreo().trim().toLowerCase());

            return clienteRepository.findById(id).map(cliente -> {
                if (!cliente.getNumeroTelefono().equals(detalles.getNumeroTelefono())
                        && clienteRepository.existsByNumeroTelefono(detalles.getNumeroTelefono())) {
                    throw new RuntimeException("El número de teléfono ya está registrado por otro cliente.");
                }
                if (!detalles.getCorreo().equals(cliente.getCorreo())) {
                    if (empleadoRepository.existsByCorreo(detalles.getCorreo())) {
                        throw new RuntimeException("El correo ya está en uso por un empleado.");
                    }
                    if (clienteRepository.existsByCorreo(detalles.getCorreo())) {
                        throw new RuntimeException("El correo ya está en uso por otro cliente activo.");
                    }
                }

                String correoViejo = cliente.getCorreo();
                String rfidHashViejo = cliente.getUidTarjeta();

                boolean correoCambiado = !correoViejo.equals(detalles.getCorreo());
                boolean rfidCambiado = false;
                String rfidPlanoNuevo = null;

                String rfidInput = detalles.getUidTarjeta();
                if (rfidInput != null && !rfidInput.trim().isEmpty()) {
                    String nuevoHash = encriptarRFID(rfidInput.trim());
                    if (!nuevoHash.equals(rfidHashViejo)) {
                        rfidCambiado = true;
                        cliente.setUidTarjeta(nuevoHash);
                        rfidPlanoNuevo = rfidInput.trim();
                    }
                }

                cliente.setNombre(detalles.getNombre());
                cliente.setApellidoPaterno(detalles.getApellidoPaterno());
                cliente.setApellidoMaterno(detalles.getApellidoMaterno());
                cliente.setNumeroTelefono(detalles.getNumeroTelefono());
                cliente.setCorreo(detalles.getCorreo());

                Cliente clienteGuardado = clienteRepository.save(cliente);

                try {
                    String apellidos = clienteGuardado.getApellidoPaterno() +
                            (clienteGuardado.getApellidoMaterno() != null
                                    && !clienteGuardado.getApellidoMaterno().isEmpty()
                                            ? " " + clienteGuardado.getApellidoMaterno()
                                            : "");
                    String nombreCompleto = clienteGuardado.getNombre() + " " + apellidos;

                    if (correoCambiado) {
                        emailService.enviarAvisoCambioCorreoViejo(correoViejo, detalles.getCorreo(), nombreCompleto);
                        byte[] tarjetaPng = tarjetaService.generarTarjeta(
                                rfidPlanoNuevo != null ? rfidPlanoNuevo : "MANTENIDO", clienteGuardado.getNombre(),
                                apellidos, "Cliente Frecuente");
                        emailService.enviarAvisoCambioCorreoNuevo(detalles.getCorreo(), nombreCompleto, tarjetaPng);
                    } else if (rfidCambiado) {
                        byte[] tarjetaPng = tarjetaService.generarTarjeta(rfidPlanoNuevo, clienteGuardado.getNombre(),
                                apellidos, "Cliente Frecuente");
                        emailService.enviarActualizacionTarjeta(detalles.getCorreo(), nombreCompleto, tarjetaPng);
                    }
                } catch (Exception ignored) {
                }

                return ResponseEntity.ok(clienteGuardado);
            }).orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al actualizar cliente: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> eliminar(@PathVariable String id) {
        return clienteRepository.findById(id).map(cliente -> {
            cliente.setEliminado(true);
            clienteRepository.save(cliente);
            return ResponseEntity.ok().build();
        }).orElse(ResponseEntity.notFound().build());
    }

    private String validarYLimpiarCliente(Cliente cliente) throws Exception {
        if (cliente.getNombre() == null || cliente.getNombre().trim().isEmpty() ||
                cliente.getApellidoPaterno() == null || cliente.getApellidoPaterno().trim().isEmpty() ||
                cliente.getApellidoMaterno() == null || cliente.getApellidoMaterno().trim().isEmpty()) {
            throw new Exception("Los nombres y apellidos no pueden estar vacíos ni contener solo espacios.");
        }
        if (cliente.getCorreo() == null || cliente.getCorreo().trim().isEmpty()) {
            throw new Exception("El correo electrónico es obligatorio.");
        }
        cliente.setNombre(cliente.getNombre().trim());
        cliente.setApellidoPaterno(cliente.getApellidoPaterno().trim());
        cliente.setApellidoMaterno(cliente.getApellidoMaterno().trim());
        cliente.setCorreo(cliente.getCorreo().trim().toLowerCase());

        String rfidPlano = cliente.getUidTarjeta();
        String rfidParaCorreo;

        if (rfidPlano == null || rfidPlano.trim().isEmpty()) {
            String nuevoRfid;
            String hashRfid;
            do {
                nuevoRfid = java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                hashRfid = encriptarRFID(nuevoRfid);
            } while (clienteRepository.existsByUidTarjeta(hashRfid)
                    || empleadoRepository.existsByUidTarjeta(hashRfid));

            cliente.setUidTarjeta(hashRfid);
            rfidParaCorreo = nuevoRfid;
        } else {
            cliente.setUidTarjeta(encriptarRFID(rfidPlano));
            rfidParaCorreo = rfidPlano;
        }

        return rfidParaCorreo;
    }

    private String encriptarRFID(String rfidPlano) {
        if (rfidPlano == null || rfidPlano.isEmpty())
            return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rfidPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Error encriptando RFID", e);
        }
    }
}