package com.minisuper.Super.controller;

import java.time.LocalDateTime;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.model.Empleado;
import com.minisuper.Super.repository.EmpleadoRepository;
import com.minisuper.Super.security.JwtUtil;
import com.minisuper.Super.service.IpAccessService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private IpAccessService ipAccessService;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> credenciales, HttpServletRequest request) {
        try {
            Integer idEmpleado = Integer.parseInt(credenciales.get("idEmpleado"));
            String contrasenaPlane = credenciales.get("contrasena");

            Empleado empleado = empleadoRepository.findById(idEmpleado).orElse(null);

            if (empleado == null) {
                return ResponseEntity.status(401).body("Personal no existente");
            }

            if (empleado.getActivo() != null && empleado.getActivo().equals("0")) {
                return ResponseEntity.status(403).body("Usuario inactivo");
            }

            String xForwardedFor = request.getHeader("X-Forwarded-For");
            String ipCliente = (xForwardedFor != null && !xForwardedFor.isEmpty())
                    ? xForwardedFor.split(",")[0].trim()
                    : request.getRemoteAddr();
            ipCliente = ipAccessService.normalizarIp(ipCliente);

            boolean esGerente = "Gerente".equalsIgnoreCase(empleado.getTipo()) ||
                    (empleado.getPermisos() != null
                            && (empleado.getPermisos() == 'S' || empleado.getPermisos() == 's'));

            if (!esGerente) {
                if (!ipAccessService.esIpPermitida(ipCliente)) {
                    return ResponseEntity.status(403).body(
                            "La dirección IP (" + ipCliente
                                    + ") no está autorizada para ingresar a la caja.");
                }
            }

            boolean passwordCorrecta = passwordEncoder.matches(contrasenaPlane, empleado.getContrasena());

            if (passwordCorrecta) {
                String permisosStr = empleado.getPermisos() != null ? String.valueOf(empleado.getPermisos()) : "N";
                String token = jwtUtil.generateToken(empleado.getIdEmpleado(), empleado.getTipo(), permisosStr);
                empleado.setSessionToken(token);
                empleado.setUltimaConexion(LocalDateTime.now());
                empleadoRepository.save(empleado);

                empleado.setContrasena(null);
                return ResponseEntity.ok(empleado);
            } else {
                return ResponseEntity.status(401).body("Usuario y/o Contraseña incorrectos");
            }

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Formato de credenciales inválido.");
        }
    }
}