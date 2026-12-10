package com.minisuper.Super.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class NumeroALetras {
    private static final String[] UNIDADES = { "", "UNO ", "DOS ", "TRES ", "CUATRO ", "CINCO ", "SEIS ", "SIETE ",
            "OCHO ", "NUEVE " };
    private static final String[] DECENAS = { "", "DIEZ ", "VEINTE ", "TREINTA ", "CUARENTA ", "CINCUENTA ", "SESENTA ",
            "SETENTA ", "OCHENTA ", "NOVENTA " };
    private static final String[] CENTENAS = { "", "CIENTO ", "DOSCIENTOS ", "TRESCIENTOS ", "CUATROCIENTOS ",
            "QUINIENTOS ", "SEISCIENTOS ", "SETECIENTOS ", "OCHOCIENTOS ", "NOVECIENTOS " };

    public static String convertirCantidadALetras(BigDecimal cantidad) {
        cantidad = cantidad.setScale(2, RoundingMode.DOWN);
        long parteEntera = cantidad.longValue();
        int parteDecimal = cantidad.remainder(BigDecimal.ONE).movePointRight(2).intValue();
        return convertirNumero(parteEntera) + "PESOS " + String.format("%02d", parteDecimal) + "/100 M.N.";
    }

    private static String convertirNumero(long numero) {
        if (numero == 0)
            return "CERO ";
        if (numero == 100)
            return "CIEN ";
        if (numero < 10)
            return UNIDADES[(int) numero];
        if (numero < 100)
            return DECENAS[(int) (numero / 10)] + (numero % 10 != 0 ? "Y " + UNIDADES[(int) (numero % 10)] : "");
        if (numero < 1000)
            return CENTENAS[(int) (numero / 100)] + convertirNumero(numero % 100);
        if (numero < 1000000)
            return convertirNumero(numero / 1000) + "MIL " + convertirNumero(numero % 1000);
        if (numero < 2000000)
            return "UN MILLON " + convertirNumero(numero % 1000000);
        return convertirNumero(numero / 1000000) + "MILLONES " + convertirNumero(numero % 1000000);
    }
}