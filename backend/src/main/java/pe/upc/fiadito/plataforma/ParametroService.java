package pe.upc.fiadito.plataforma;

import org.springframework.stereotype.Service;
import pe.upc.fiadito.shared.Estados.Moneda;
import pe.upc.fiadito.shared.NegocioException;
import pe.upc.fiadito.shared.Reloj;

import java.math.BigDecimal;

/**
 * Devuelve la tasa máxima vigente para validar las tasas de los clientes.
 */
@Service
public class ParametroService {

    private final ParametroGlobalRepository repo;
    private final Reloj reloj;

    public ParametroService(ParametroGlobalRepository repo, Reloj reloj) {
        this.repo = repo;
        this.reloj = reloj;
    }

    public ParametroGlobal vigente() {
        var hoy = reloj.hoy();
        return repo.findFirstByVigenciaDesdeLessThanEqualAndVigenciaHastaGreaterThanEqualOrderByVigenciaDesdeDesc(hoy, hoy)
                .or(repo::findFirstByOrderByVigenciaDesdeDesc)
                .orElseThrow(() -> new NegocioException("El administrador de la plataforma aún no registró la tasa máxima del BCRP"));
    }

    public BigDecimal topePara(Moneda moneda) {
        ParametroGlobal p = vigente();
        return moneda == Moneda.USD ? p.getTasaMaxUsd() : p.getTasaMaxPen();
    }
}
