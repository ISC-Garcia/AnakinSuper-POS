package com.minisuper.Super.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.minisuper.Super.model.ConfiguracionSucursal;
import com.minisuper.Super.model.RedesPermitidas;
import com.minisuper.Super.repository.RedesPermitidasRepository;
import com.minisuper.Super.service.ConfiguracionSucursalService;
import com.minisuper.Super.service.IpAccessService;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/sucursal")
public class ConfiguracionSucursalController {

    @Autowired
    private ConfiguracionSucursalService sucursalService;

    @Autowired
    private RedesPermitidasRepository redesRepository;

    @Autowired
    private IpAccessService ipAccessService;

    @GetMapping("/configuracion")
    public ResponseEntity<ConfiguracionSucursal> obtenerConfiguracion() {
        return ResponseEntity.ok(sucursalService.obtenerConfiguracion());
    }

    @PreAuthorize("hasRole('Gerente') or (hasRole('Encargado') and hasAuthority('PERMISO_ESPECIAL'))")
    @PutMapping("/configuracion")
    public ResponseEntity<?> actualizarConfiguracion(@RequestBody ConfiguracionSucursal config) {
        try {
            if (config.getNombreComercial() == null || config.getNombreComercial().trim().isEmpty() ||
                    config.getRfc() == null || config.getRfc().trim().isEmpty() ||
                    config.getDireccion() == null || config.getDireccion().trim().isEmpty()) {
                return ResponseEntity.badRequest()
                        .body("Los campos Nombre Comercial, RFC y Dirección son estrictamente obligatorios.");
            }
            return ResponseEntity.ok(sucursalService.actualizarConfiguracion(config));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al actualizar la configuración: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('Gerente')")
    @GetMapping("/redes")
    public ResponseEntity<List<RedesPermitidas>> obtenerRedesPermitidas() {
        return ResponseEntity.ok(redesRepository.findAll());
    }

    @PreAuthorize("hasRole('Gerente')")
    @PostMapping("/redes")
    public ResponseEntity<?> registrarRedPermitida(@RequestBody RedesPermitidas red) {
        try {
            if (red.getNombreIdentificador() == null || red.getNombreIdentificador().trim().isEmpty() ||
                    red.getDireccionIp() == null || red.getDireccionIp().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("El nombre identificador y la IP/rango CIDR son obligatorios.");
            }
            red.setNombreIdentificador(red.getNombreIdentificador().trim());
            red.setDireccionIp(ipAccessService.normalizarIp(red.getDireccionIp().trim()));
            if (red.getActivo() == null)
                red.setActivo(true);

            return ResponseEntity.ok(redesRepository.save(red));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error al registrar red perimetral: " + e.getMessage());
        }
    }

    @PreAuthorize("hasRole('Gerente')")
    @PutMapping("/redes/{id}")
    public ResponseEntity<?> actualizarRedPermitida(@PathVariable Integer id, @RequestBody RedesPermitidas detalles) {
        return redesRepository.findById(id).map(red -> {
            red.setNombreIdentificador(detalles.getNombreIdentificador().trim());
            red.setDireccionIp(ipAccessService.normalizarIp(detalles.getDireccionIp().trim()));
            red.setActivo(detalles.getActivo());
            return ResponseEntity.ok(redesRepository.save(red));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PreAuthorize("hasRole('Gerente')")
    @DeleteMapping("/redes/{id}")
    public ResponseEntity<?> eliminarRedPermitida(@PathVariable Integer id) {
        return redesRepository.findById(id).map(red -> {
            redesRepository.delete(red);
            return ResponseEntity.ok().build();
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/ip-actual")
    public ResponseEntity<?> obtenerIpActual(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        String ip = (xForwardedFor != null && !xForwardedFor.isEmpty()) ? xForwardedFor.split(",")[0].trim()
                : request.getRemoteAddr();
        return ResponseEntity.ok(Map.of("ipDetectada", ipAccessService.normalizarIp(ip)));
    }
}