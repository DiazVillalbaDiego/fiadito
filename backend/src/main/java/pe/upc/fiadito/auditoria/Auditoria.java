package pe.upc.fiadito.auditoria;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Registro de trazabilidad: quién hizo qué operación, cuándo, desde qué IP y qué cambió.
 */
@Entity
@Table(name = "auditoria", indexes = @Index(name = "ix_auditoria_fecha", columnList = "fecha_hora"))
@Getter
@Setter
@NoArgsConstructor
public class Auditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_log")
    private Long id;

    @Column(name = "id_usuario")
    private Long idUsuario;

    @Column(name = "usuario", nullable = false, length = 100)
    private String usuario;

    @Column(name = "id_tienda")
    private Long idTienda;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(length = 45)
    private String ip;

    @Column(nullable = false, length = 30)
    private String operacion;

    @Column(nullable = false, length = 30)
    private String tabla;

    @Column(name = "id_registro")
    private Long idRegistro;

    @Column(name = "valor_anterior", columnDefinition = "text")
    private String valorAnterior;

    @Column(name = "valor_nuevo", columnDefinition = "text")
    private String valorNuevo;
}
