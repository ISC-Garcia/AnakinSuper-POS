package com.minisuper.Super.controller;

import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.repository.ClienteRepository;
import com.minisuper.Super.repository.ProveedorRepository;
import com.minisuper.Super.security.Auditable;
import com.minisuper.Super.service.TarjetaDigitalService;
import com.minisuper.Super.service.EmailService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Random;

@RestController
@RequestMapping("/api/empleados")
public class EmpleadoController {

    @Autowired
    private EmpleadoRepository empleadoRepository;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private ProveedorRepository proveedorRepository;
    @Autowired
    private TarjetaDigitalService tarjetaService;
    @Autowired
    private EmailService emailService;

    private boolean esUsuarioGerente() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || auth.getName() == null)
                return false;
            Integer idAuth = Integer.parseInt(auth.getName());
            Empleado actual = empleadoRepository.findById(idAuth).orElse(null);
            return actual != null && "Gerente".equalsIgnoreCase(actual.getTipo());
        } catch (Exception e) {
            return false;
        }
    }

    // Permitido a todos los roles para autorizaciones con tarjeta RFID en caja
    @GetMapping("/tarjeta/{uid}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<Empleado> buscarPorTarjeta(@PathVariable String uid) {
        String hashRfid = encriptarRFID(uid);
        return empleadoRepository.findByUidTarjeta(hashRfid)
                .or(() -> empleadoRepository.findByUidTarjeta(uid.trim()))
                .filter(e -> e.getEliminado() == null || !e.getEliminado())
                .map(e -> {
                    e.setContrasena(null);
                    return ResponseEntity.ok(e);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Consulta de colaborador individual por ID (contraseña en null)
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public ResponseEntity<Empleado> obtenerPorId(@PathVariable Integer id) {
        return empleadoRepository.findById(id)
                .filter(e -> e.getEliminado() == null || !e.getEliminado())
                .map(e -> {
                    e.setContrasena(null);
                    return ResponseEntity.ok(e);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Permitido a todos los colaboradores con contraseña en null para mostrar
    // nombres en Tickets e Historial
    @GetMapping
    @PreAuthorize("hasAnyRole('Gerente', 'Encargado', 'Empleado')")
    public List<Empleado> obtenerTodos() {
        List<Empleado> empleados = empleadoRepository.findByEliminadoFalse();
        empleados.forEach(e -> e.setContrasena(null));
        return empleados;
    }

    private void validarYLimpiarEmpleado(Empleado empleado) throws Exception {
        if (empleado.getNombre() == null || empleado.getNombre().trim().isEmpty() ||
                empleado.getApellidoPaterno() == null || empleado.getApellidoPaterno().trim().isEmpty()) {
            throw new Exception("El nombre y apellido no pueden estar vacíos ni ser solo espacios.");
        }
        if (empleado.getCorreo() == null || empleado.getCorreo().trim().isEmpty()) {
            throw new Exception("El correo electrónico es obligatorio.");
        }
        empleado.setNombre(empleado.getNombre().trim());
        empleado.setApellidoPaterno(empleado.getApellidoPaterno().trim());
        if (empleado.getApellidoMaterno() != null) {
            empleado.setApellidoMaterno(empleado.getApellidoMaterno().trim());
        }
        empleado.setCorreo(empleado.getCorreo().trim().toLowerCase());
    }

    private void validarCorreoUnico(String correo, Integer idExcluir) throws Exception {
        if (clienteRepository.existsByCorreo(correo))
            throw new Exception("El correo ya está registrado en un Cliente.");
        if (proveedorRepository.existsByCorreo(correo))
            throw new Exception("El correo ya está registrado en un Proveedor.");

        Optional<Empleado> emp = empleadoRepository.findByCorreo(correo);
        if (emp.isPresent() && (idExcluir == null || !emp.get().getIdEmpleado().equals(idExcluir))) {
            throw new Exception("El correo ya está en uso por otro Empleado activo.");
        }
    }

    private void gestionarRFID(Empleado empleado) {
        if ("Gerente".equals(empleado.getTipo()) || "Encargado".equals(empleado.getTipo())) {
            if (empleado.getUidTarjeta() == null || empleado.getUidTarjeta().trim().isEmpty()) {
                String nuevoRfid;
                do {
                    nuevoRfid = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                } while (empleadoRepository.existsByUidTarjeta(nuevoRfid)
                        || clienteRepository.existsByUidTarjeta(nuevoRfid));
                empleado.setUidTarjeta(nuevoRfid);
            } else {
                if (clienteRepository.existsByUidTarjeta(empleado.getUidTarjeta())) {
                    throw new RuntimeException("La tarjeta RFID escaneada ya pertenece a un Cliente.");
                }
            }
        } else {
            empleado.setUidTarjeta(UUID.randomUUID().toString() + "-" + System.currentTimeMillis());
        }
    }

    @Auditable(modulo = "EMPLEADOS", accion = "CREAR_EMPLEADO")
    @PostMapping
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> crearEmpleado(@RequestBody Empleado empleado) {
        try {
            validarYLimpiarEmpleado(empleado);
            validarCorreoUnico(empleado.getCorreo(), null);

            boolean isGerente = esUsuarioGerente();
            if (!isGerente) {
                if ("Gerente".equalsIgnoreCase(empleado.getTipo())) {
                    return ResponseEntity.status(403).body(
                            "Operación denegada: Un encargado no tiene autorización para dar de alta a un Gerente.");
                }
                if (empleado.getPermisos() != null
                        && (empleado.getPermisos() == 'S' || empleado.getPermisos() == 's')) {
                    return ResponseEntity.status(403)
                            .body("Operación denegada: Solo el Gerente puede otorgar Permisos Especiales ('S').");
                }
            }

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            String contrasenaPlana = UUID.randomUUID().toString().substring(0, 8);

            Optional<Empleado> empExistente = empleadoRepository.findByCorreo(empleado.getCorreo());
            if (empExistente.isPresent()) {
                Empleado recuperado = empExistente.get();
                if (recuperado.getEliminado()) {
                    recuperado.setEliminado(false);
                    recuperado.setNombre(empleado.getNombre());
                    recuperado.setApellidoPaterno(empleado.getApellidoPaterno());
                    recuperado.setApellidoMaterno(empleado.getApellidoMaterno());
                    recuperado.setTipo(empleado.getTipo());
                    recuperado.setPermisos(empleado.getPermisos());
                    recuperado.setActivo("1");
                    recuperado.setContrasena(encoder.encode(contrasenaPlana));
                    gestionarRFID(recuperado);

                    Empleado empGuardado = empleadoRepository.save(recuperado);
                    enviarCorreoBienvenida(empGuardado, contrasenaPlana);
                    return ResponseEntity.ok(empGuardado);
                }
            }

            Integer nuevoId;
            Random random = new Random();
            do {
                nuevoId = 100000 + random.nextInt(900000);
            } while (empleadoRepository.existsById(nuevoId));

            empleado.setIdEmpleado(nuevoId);
            empleado.setActivo("1");
            empleado.setEliminado(false);
            empleado.setContrasena(encoder.encode(contrasenaPlana));
            gestionarRFID(empleado);

            Empleado empGuardado = empleadoRepository.save(empleado);
            enviarCorreoBienvenida(empGuardado, contrasenaPlana);
            return ResponseEntity.ok(empGuardado);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @Auditable(modulo = "EMPLEADOS", accion = "ACTUALIZAR_EMPLEADO")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> actualizarEmpleado(@PathVariable Integer id, @RequestBody Empleado detalles) {
        try {
            validarYLimpiarEmpleado(detalles);
            validarCorreoUnico(detalles.getCorreo(), id);

            boolean isGerente = esUsuarioGerente();

            return empleadoRepository.findById(id).map(empleado -> {
                if (!isGerente) {
                    if ("Gerente".equalsIgnoreCase(empleado.getTipo())) {
                        throw new RuntimeException(
                                "Acceso denegado: No tiene privilegios para modificar a un Gerente.");
                    }
                    if ("Gerente".equalsIgnoreCase(detalles.getTipo())) {
                        throw new RuntimeException(
                                "Acceso denegado: No puede promover a otro usuario al rol de Gerente.");
                    }
                    if (detalles.getPermisos() != null
                            && (detalles.getPermisos() == 'S' || detalles.getPermisos() == 's')
                            && (empleado.getPermisos() == null || empleado.getPermisos() == 'N'
                                    || empleado.getPermisos() == 'n')) {
                        throw new RuntimeException(
                                "Acceso denegado: Solo el Gerente puede otorgar Permisos Especiales ('S').");
                    }
                }

                empleado.setNombre(detalles.getNombre());
                empleado.setApellidoPaterno(detalles.getApellidoPaterno());
                empleado.setApellidoMaterno(detalles.getApellidoMaterno());
                empleado.setTipo(detalles.getTipo());
                empleado.setPermisos(detalles.getPermisos());
                empleado.setCorreo(detalles.getCorreo());
                empleado.setActivo(detalles.getActivo());

                empleado.setUidTarjeta(detalles.getUidTarjeta());
                gestionarRFID(empleado);

                return ResponseEntity.ok(empleadoRepository.save(empleado));
            }).orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @Auditable(modulo = "EMPLEADOS", accion = "RESET_PASSWORD_EMPLEADO")
    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> restablecerContrasena(@PathVariable Integer id) {
        try {
            Empleado empleado = empleadoRepository.findById(id)
                    .orElseThrow(() -> new Exception("Empleado no encontrado con ID: " + id));

            boolean isGerente = esUsuarioGerente();
            if (!isGerente && "Gerente".equalsIgnoreCase(empleado.getTipo())) {
                return ResponseEntity.status(403)
                        .body("Operación denegada: Un encargado no puede restablecer la contraseña de un Gerente.");
            }

            if (empleado.getEliminado() != null && empleado.getEliminado()) {
                return ResponseEntity.badRequest()
                        .body("No se puede restablecer la clave a un colaborador dado de baja.");
            }

            if (empleado.getCorreo() == null || empleado.getCorreo().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El colaborador no tiene un correo electrónico registrado.");
            }

            String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
            StringBuilder sb = new StringBuilder();
            Random rnd = new Random();
            for (int i = 0; i < 8; i++) {
                sb.append(chars.charAt(rnd.nextInt(chars.length())));
            }
            String nuevaContrasenaPlana = sb.toString();

            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            empleado.setContrasena(encoder.encode(nuevaContrasenaPlana));
            empleado.setSessionToken(null);
            Empleado guardado = empleadoRepository.save(empleado);

            String apellidos = guardado.getApellidoPaterno()
                    + (guardado.getApellidoMaterno() != null ? " " + guardado.getApellidoMaterno() : "");
            String nombreCompleto = guardado.getNombre() + " " + apellidos;

            byte[] tarjetaPng = tarjetaService.generarTarjeta(
                    guardado.getUidTarjeta(), guardado.getNombre(), apellidos, guardado.getTipo());

            emailService.enviarRestablecerPasswordEmpleado(
                    guardado.getCorreo(), nombreCompleto, nuevaContrasenaPlana, guardado.getIdEmpleado().toString(),
                    tarjetaPng);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Contraseña restablecida exitosamente y enviada al correo: " + guardado.getCorreo()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al restablecer contraseña: " + e.getMessage());
        }
    }

    @Auditable(modulo = "EMPLEADOS", accion = "ELIMINAR_EMPLEADO")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    public ResponseEntity<?> eliminarEmpleado(@PathVariable Integer id) {
        Empleado target = empleadoRepository.findById(id).orElse(null);
        if (target == null)
            return ResponseEntity.notFound().build();

        if (id == 1) {
            return ResponseEntity.badRequest().body("El Administrador principal (ID 1) no puede ser eliminado.");
        }

        boolean isGerente = esUsuarioGerente();
        if (!isGerente && "Gerente".equalsIgnoreCase(target.getTipo())) {
            return ResponseEntity.status(403)
                    .body("Operación denegada: Un encargado no puede dar de baja a un Gerente.");
        }

        target.setEliminado(true);
        target.setActivo("0");
        empleadoRepository.save(target);
        return ResponseEntity.ok().build();
    }

    private void enviarCorreoBienvenida(Empleado empleado, String contrasenaPlana) throws Exception {
        if (empleado.getCorreo() != null && !empleado.getCorreo().isEmpty()) {
            String apellidos = empleado.getApellidoPaterno()
                    + (empleado.getApellidoMaterno() != null ? " " + empleado.getApellidoMaterno() : "");
            String nombreCompleto = empleado.getNombre() + " " + apellidos;
            byte[] tarjetaPng = tarjetaService.generarTarjeta(empleado.getUidTarjeta(), empleado.getNombre(), apellidos,
                    empleado.getTipo());
            emailService.enviarBienvenidaEmpleado(empleado.getCorreo(), nombreCompleto, contrasenaPlana,
                    empleado.getIdEmpleado().toString(), tarjetaPng);
        }
    }

    private String encriptarRFID(String rfidPlano) {
        if (rfidPlano == null || rfidPlano.isEmpty())
            return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rfidPlano.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            return rfidPlano;
        }
    }
}