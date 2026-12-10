package com.minisuper.Super.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.minisuper.Super.model.ConfiguracionSucursal;
import com.minisuper.Super.repository.ConfiguracionSucursalRepository;

@Service
public class ConfiguracionSucursalService {

    @Autowired
    private ConfiguracionSucursalRepository configuracionRepository;

    public ConfiguracionSucursal obtenerConfiguracion() {
        return configuracionRepository.findAll().stream().findFirst().orElseGet(() -> {
            ConfiguracionSucursal def = new ConfiguracionSucursal();
            def.setNombreComercial("Anakin's Super");
            def.setRazonSocial("Anakin Supermercados S.A. de C.V.");
            def.setRfc("ABC123456XYZ");
            def.setDireccion("Dirección de demostración");
            def.setTelefono("0000000000");
            def.setCorreoContacto("sucursal@example.com");
            def.setLemaTicket("Los guardianes de tu dinero");
            def.setPieTicket("GRACIAS POR SU COMPRA, VUELVA PRONTO");
            def.setLogotipoUrl("/logo.png");
            def.setImpresoraPredeterminada("POS-58");
            return configuracionRepository.save(def);
        });
    }

    public ConfiguracionSucursal actualizarConfiguracion(ConfiguracionSucursal nuevaConfig) {
        ConfiguracionSucursal actual = obtenerConfiguracion();

        actual.setNombreComercial(nuevaConfig.getNombreComercial().trim());
        actual.setRazonSocial(nuevaConfig.getRazonSocial().trim());
        actual.setRfc(nuevaConfig.getRfc().trim().toUpperCase());
        actual.setDireccion(nuevaConfig.getDireccion().trim());
        actual.setTelefono(nuevaConfig.getTelefono().trim());
        actual.setCorreoContacto(nuevaConfig.getCorreoContacto().trim().toLowerCase());
        actual.setLemaTicket(nuevaConfig.getLemaTicket() != null ? nuevaConfig.getLemaTicket().trim() : "");
        actual.setPieTicket(nuevaConfig.getPieTicket() != null ? nuevaConfig.getPieTicket().trim() : "");
        actual.setLogotipoUrl(nuevaConfig.getLogotipoUrl() != null ? nuevaConfig.getLogotipoUrl().trim() : "/logo.png");
        actual.setImpresoraPredeterminada(
                nuevaConfig.getImpresoraPredeterminada() != null ? nuevaConfig.getImpresoraPredeterminada().trim()
                        : "POS-58");

        return configuracionRepository.save(actual);
    }
}