package pe.upc.fiadito.shared;

/**
 * Valores fijos que se guardan como texto en la base de datos.
 */
public final class Estados {

    private Estados() {
    }

    public enum Perfil { ADMIN_PLATAFORMA, ADMIN_NEGOCIO, CLIENTE }

    public enum EstadoUsuario { ACTIVO, BLOQUEADO, BAJA }

    public enum EstadoRegistro { ACTIVO, BAJA }

    public enum Modalidad { FIN_MES, CUOTAS }

    public enum EstadoVenta { PENDIENTE, EN_ESTADO, PAGADA }

    public enum EstadoCuota { PENDIENTE, EN_ESTADO, PAGADA }

    public enum EstadoCuenta { PENDIENTE, PAGADO }

    public enum Moneda { PEN, USD }

    public enum TipoItem { PRODUCTO, SERVICIO }

    public enum TipoItems { PRODUCTOS, SERVICIOS, AMBOS }
}
