package com.minisuper.Super.service;

import java.net.InetAddress;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.minisuper.Super.model.RedesPermitidas;
import com.minisuper.Super.repository.RedesPermitidasRepository;

@Service
public class IpAccessService {

    @Autowired
    private RedesPermitidasRepository redesPermitidasRepository;

    public String normalizarIp(String ip) {
        if (ip == null || ip.trim().isEmpty()) {
            return "127.0.0.1";
        }
        String ipLimpia = ip.trim();
        if ("0:0:0:0:0:0:0:1".equals(ipLimpia) || "::1".equals(ipLimpia)) {
            return "127.0.0.1";
        }
        return ipLimpia;
    }

    public boolean esIpPermitida(String clientIp) {
        String ip = normalizarIp(clientIp);
        List<RedesPermitidas> redesActivas = redesPermitidasRepository.findByActivoTrue();

        if (redesActivas.isEmpty()) {
            return "127.0.0.1".equals(ip);
        }

        for (RedesPermitidas red : redesActivas) {
            String patron = red.getDireccionIp() != null ? red.getDireccionIp().trim() : "";
            if (patron.isEmpty())
                continue;

            if (patron.contains("/")) {
                if (coincideConCidr(ip, patron)) {
                    return true;
                }
            } else {
                if (patron.equals(ip)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean coincideConCidr(String ipStr, String cidrStr) {
        try {
            String[] partes = cidrStr.split("/");
            if (partes.length != 2)
                return false;

            String baseIpStr = partes[0].trim();
            int prefijo = Integer.parseInt(partes[1].trim());

            byte[] ipBytes = InetAddress.getByName(ipStr).getAddress();
            byte[] baseBytes = InetAddress.getByName(baseIpStr).getAddress();

            if (ipBytes.length != baseBytes.length)
                return false;

            int bytesCompletos = prefijo / 8;
            for (int i = 0; i < bytesCompletos; i++) {
                if (ipBytes[i] != baseBytes[i])
                    return false;
            }

            int bitsRestantes = prefijo % 8;
            if (bitsRestantes > 0 && bytesCompletos < ipBytes.length) {
                int mascara = (0xFF << (8 - bitsRestantes)) & 0xFF;
                return (ipBytes[bytesCompletos] & mascara) == (baseBytes[bytesCompletos] & mascara);
            }

            return true;
        } catch (Exception e) {
            return false;
        }
    }
}