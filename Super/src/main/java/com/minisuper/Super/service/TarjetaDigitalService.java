package com.minisuper.Super.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageConfig;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

@Service
public class TarjetaDigitalService {

    public byte[] generarTarjeta(String uid, String nombreCliente, String apellidoCliente, String rolOPuesto)
            throws Exception {
        int anchoTarjeta = 600;
        int altoTarjeta = 350;
        int radioEsquinas = 35;

        BufferedImage tarjeta = new BufferedImage(anchoTarjeta, altoTarjeta, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tarjeta.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        GradientPaint gradient = new GradientPaint(0, 0, new Color(20, 70, 130), anchoTarjeta, altoTarjeta,
                new Color(90, 160, 220));
        g.setPaint(gradient);
        Shape roundedRect = new RoundRectangle2D.Double(0, 0, anchoTarjeta, altoTarjeta, radioEsquinas, radioEsquinas);
        g.fill(roundedRect);

        try (var logoFile = getClass().getResourceAsStream("/logo.png")) {
            if (logoFile != null) {
                BufferedImage logo = ImageIO.read(logoFile);
                if (logo != null) {
                    double escala = Math.min(258.0 / logo.getWidth(), 66.0 / logo.getHeight());
                    int ancho = (int) Math.round(logo.getWidth() * escala);
                    int alto = (int) Math.round(logo.getHeight() * escala);
                    g.setColor(Color.WHITE);
                    g.fillRoundRect(40, 32, 282, 84, 13, 13);
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.drawImage(logo, 40 + (282 - ancho) / 2, 32 + (84 - alto) / 2, ancho, alto, null);
                }
            }
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 18));
        g.drawString(rolOPuesto, 40, 155);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString(nombreCliente, 40, 191);
        g.drawString(apellidoCliente, 40, 223);

        // El margen blanco mantiene el código legible al escanearlo.
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 1);
        QRCodeWriter qrWriter = new QRCodeWriter();
        String qrContent = (uid != null && !uid.isEmpty()) ? uid : "SIN_ASIGNAR";
        BitMatrix bitMatrix = qrWriter.encode(qrContent, BarcodeFormat.QR_CODE, 150, 150, hints);

        BufferedImage qrImage = MatrixToImageWriter.toBufferedImage(bitMatrix,
                new MatrixToImageConfig(0xFF1E293B, 0xFFFFFFFF));

        BufferedImage qrConBorde = new BufferedImage(160, 160, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gQR = qrConBorde.createGraphics();
        gQR.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gQR.setColor(Color.WHITE);
        gQR.fillRoundRect(0, 0, 160, 160, 15, 15);
        gQR.drawImage(qrImage, 5, 5, 150, 150, null);

        gQR.dispose();
        g.drawImage(qrConBorde, anchoTarjeta - 180, altoTarjeta - 180, null);
        g.dispose();

        tarjeta = aplicarMascaraRedonda(tarjeta, radioEsquinas);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(tarjeta, "png", baos);
        return baos.toByteArray();
    }

    private BufferedImage aplicarMascaraRedonda(BufferedImage imagen, int radioEsquinas) {
        int ancho = imagen.getWidth();
        int alto = imagen.getHeight();
        BufferedImage mascara = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = mascara.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setComposite(AlphaComposite.Clear);
        g2.fillRect(0, 0, ancho, alto);
        g2.setComposite(AlphaComposite.Src);
        g2.setColor(Color.WHITE);
        g2.fill(new RoundRectangle2D.Double(0, 0, ancho, alto, radioEsquinas, radioEsquinas));
        g2.dispose();

        BufferedImage resultado = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gFinal = resultado.createGraphics();
        gFinal.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gFinal.setComposite(AlphaComposite.Src);
        gFinal.drawImage(imagen, 0, 0, null);
        gFinal.setComposite(AlphaComposite.DstIn);
        gFinal.drawImage(mascara, 0, 0, null);
        gFinal.dispose();

        return resultado;
    }
}