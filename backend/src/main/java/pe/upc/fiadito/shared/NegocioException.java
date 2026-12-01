package pe.upc.fiadito.shared;

/**
 * Error de una regla del negocio; el mensaje se muestra tal cual al usuario.
 */
public class NegocioException extends RuntimeException {
    public NegocioException(String mensaje) {
        super(mensaje);
    }
}
