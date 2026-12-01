package pe.upc.fiadito.shared;

/**
 * El registro pedido no existe o no pertenece a la tienda del usuario.
 */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
