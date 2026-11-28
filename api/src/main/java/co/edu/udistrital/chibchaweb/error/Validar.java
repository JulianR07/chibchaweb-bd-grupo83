package co.edu.udistrital.chibchaweb.error;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/** Validaciones simples de entrada. Cada una lanza ApiException 400 si falla. */
public final class Validar {

    private Validar() { }

    public static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw ApiException.invalido("El campo '" + campo + "' es obligatorio");
        }
        return valor.trim();
    }

    public static <T> T requerido(T valor, String campo) {
        if (valor == null) {
            throw ApiException.invalido("El campo '" + campo + "' es obligatorio");
        }
        return valor;
    }

    /** Número de tarjeta: 13 a 19 dígitos, dígito de control Luhn y prefijo acorde a la franquicia. */
    public static String tarjeta(String numero, String franquicia) {
        String n = texto(numero, "numero_tarjeta").replaceAll("[\\s-]", "");
        String f = texto(franquicia, "franquicia_tarjeta").toUpperCase();
        if (!n.matches("\\d{13,19}")) {
            throw ApiException.invalido("El número de tarjeta debe tener entre 13 y 19 dígitos");
        }
        if (!luhn(n)) {
            throw ApiException.invalido("El número de tarjeta no es válido (falla el dígito de control)");
        }
        boolean prefijoOk = switch (f) {
            case "VISA" -> n.startsWith("4");
            case "MASTERCARD" -> n.matches("^(5[1-5]|2[2-7]).*");
            case "DINERS" -> n.matches("^(30|36|38|39).*");
            default -> throw ApiException.invalido("La franquicia debe ser VISA, MASTERCARD o DINERS (RN-08)");
        };
        if (!prefijoOk) {
            throw ApiException.invalido("El número de tarjeta no corresponde a la franquicia " + f);
        }
        return n;
    }

    /** Fecha de expiración en formato AAAA-MM; la tarjeta no puede estar vencida (RF-08). */
    public static LocalDate expiracion(String valor) {
        try {
            LocalDate fin = YearMonth.parse(texto(valor, "expiracion_tarjeta")).atEndOfMonth();
            if (fin.isBefore(LocalDate.now())) {
                throw ApiException.invalido("La tarjeta está vencida (RF-08)");
            }
            return fin;
        } catch (DateTimeParseException e) {
            throw ApiException.invalido("La expiración debe tener el formato AAAA-MM (ej.: 2028-12)");
        }
    }

    /** El código de seguridad se valida pero NUNCA se almacena (buena práctica PCI). */
    public static void codigoSeguridad(String cvv) {
        if (cvv == null || !cvv.matches("\\d{3,4}")) {
            throw ApiException.invalido("El código de seguridad debe tener 3 o 4 dígitos");
        }
    }

    private static boolean luhn(String n) {
        int suma = 0;
        boolean doblar = false;
        for (int i = n.length() - 1; i >= 0; i--) {
            int d = n.charAt(i) - '0';
            if (doblar) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            suma += d;
            doblar = !doblar;
        }
        return suma % 10 == 0;
    }
}
