package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.RuoloRepository;
import exolab.banca.model.Ruolo;
import exolab.banca.utility.errors.BusinessException;

/**
 * Logica di business sui Ruoli. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: NON possiede la
 * transazione ne' la sessione. La {@link SqlSession} gli arriva come PARAMETRO dai
 * metodi (la apre e la governa la testa) e viene solo girata ai repository statici.
 * Qui vive solo la logica di dominio; le eccezioni risalgono intatte alla testa,
 * che le logga, mappa ed esegue il rollback.
 */
@Stateful
public class RuoloController {
	private static final Logger log = LogManager.getLogger(RuoloController.class);

	public List<Ruolo> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Ruolo> listaRuoli = new RuoloRepository().findAll(sessione);
			log.debug("trovati {}", listaRuoli);
			return listaRuoli;
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Lookup per id. Il RuoloRepository lancia EntitaNonTrovataException (404) se l'id
	 * non esiste.
	 */
	public Ruolo findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Ruolo ruoloTrovato = new RuoloRepository().findById(sessione, id);
			log.debug("trovato {}", ruoloTrovato);
			return ruoloTrovato;
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
