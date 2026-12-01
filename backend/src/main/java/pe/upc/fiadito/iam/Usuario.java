package pe.upc.fiadito.iam;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.upc.fiadito.shared.Estados.EstadoUsuario;
import pe.upc.fiadito.shared.Estados.Perfil;

import java.time.LocalDateTime;

/**
 * Cuenta de acceso de cualquier perfil (plataforma, negocio o cliente).
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String correo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "clave_hash", nullable = false, length = 255)
    private String claveHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private EstadoUsuario estado = EstadoUsuario.ACTIVO;

    @Column(name = "intentos_fallidos", nullable = false)
    private short intentosFallidos = 0;

    @Column(name = "mfa_codigo", length = 6)
    private String mfaCodigo;

    @Column(name = "mfa_expira")
    private LocalDateTime mfaExpira;

    public Usuario(String correo, String nombre, String claveHash, Perfil perfil) {
        this.correo = correo;
        this.nombre = nombre;
        this.claveHash = claveHash;
        this.perfil = perfil;
    }
}
