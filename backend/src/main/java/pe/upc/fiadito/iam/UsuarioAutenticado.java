package pe.upc.fiadito.iam;

import pe.upc.fiadito.shared.Estados.Perfil;

/**
 * Datos del usuario que vienen en el token: quién es, su perfil y su tienda (si es admin de negocio).
 */
public record UsuarioAutenticado(Long id, String correo, Perfil perfil, Long idTienda) {
}
