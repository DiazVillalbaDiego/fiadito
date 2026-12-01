package pe.upc.fiadito.iam;

import pe.upc.fiadito.shared.NegocioException;

import java.security.SecureRandom;

/**
 * Reglas de contraseña segura: mínimo 8 caracteres, con mayúscula, número y símbolo.
 */
public final class PoliticaClave {

    private static final SecureRandom RANDOM = new SecureRandom();

    private PoliticaClave() {
    }

    public static void validar(String clave) {
        if (clave == null || clave.length() < 8
                || !clave.matches(".*[A-Z].*")
                || !clave.matches(".*\\d.*")
                || !clave.matches(".*[^A-Za-z0-9].*")) {
            throw new NegocioException("La contraseña debe tener mínimo 8 caracteres, con mayúscula, número y símbolo");
        }
    }

    /** Genera una clave temporal que cumple la política. */
    public static String temporal() {
        String letras = "abcdefghjkmnpqrstuvwxyz";
        StringBuilder sb = new StringBuilder("Fd");
        for (int i = 0; i < 5; i++) {
            sb.append(letras.charAt(RANDOM.nextInt(letras.length())));
        }
        sb.append(10 + RANDOM.nextInt(90)).append('#');
        return sb.toString();
    }
}
