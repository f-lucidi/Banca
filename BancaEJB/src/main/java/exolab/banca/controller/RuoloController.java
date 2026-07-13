package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.RuoloRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Ruolo;
import exolab.banca.utility.errors.BusinessException;

/**
 * Logica di business sui Ruoli. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: NON possiede la
 * transazione. Riceve dalla testa la {@link org.apache.ibatis.session.SqlSession} via
 * {@code impostaSessione(...)} (ereditato da {@link SqlSessionHandler}) e ci lavora
 * tramite {@code getSqlSession()}; apertura, commit, rollback e chiusura le fa la
 * testa. Qui vive solo la logica di dominio; le eccezioni risalgono intatte alla testa,
 * che le logga, mappa ed esegue il rollback.
 */
@Stateful
public class RuoloController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(RuoloController.class);

	public List<Ruolo> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Ruolo> listaRuoli = new RuoloRepository(getSqlSession()).findAll();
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
	public Ruolo findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Ruolo ruoloTrovato = new RuoloRepository(getSqlSession()).findById(id);
			log.debug("trovato {}", ruoloTrovato);
			return ruoloTrovato;
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
