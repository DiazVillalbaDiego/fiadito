package pe.upc.fiadito.clientes;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.upc.fiadito.shared.Estados.EstadoRegistro;

import java.util.List;
import java.util.Optional;

/**
 * Acceso a los clientes.
 */
public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    List<Cliente> findByTiendaIdOrderByNombresAsc(Long idTienda);

    List<Cliente> findByTiendaIdAndEstado(Long idTienda, EstadoRegistro estado);

    Optional<Cliente> findByIdAndTiendaId(Long id, Long idTienda);

    boolean existsByTiendaIdAndDni(Long idTienda, String dni);

    List<Cliente> findByUsuarioIdAndEstado(Long idUsuario, EstadoRegistro estado);

    Optional<Cliente> findFirstByUsuarioIdAndTiendaId(Long idUsuario, Long idTienda);

    List<Cliente> findByEstadoAndCondicionDiaCorte(EstadoRegistro estado, short diaCorte);
}
