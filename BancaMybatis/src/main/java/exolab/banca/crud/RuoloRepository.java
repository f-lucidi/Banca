package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.RuoloMapper;
import exolab.banca.model.Ruolo;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Ruolo (sola lettura).
 *
 * Classe di soli metodi STATICI: NON possiede la SqlSession. La sessione le arriva
 * come PARAMETRO da chi ha aperto la transazione (la testa {@link SqlSessionHandler}
 * / CommonController). Nessuno stato d'istanza, nessun costruttore. La LETTURA mappa
 * gli errori tecnici -> BusinessException (500).
 */
public final class RuoloRepository {
	private static final Logger log = LogManager.getLogger(RuoloRepository.class);

	private RuoloRepository() {
		// utility class: solo metodi statici, nessuna istanza
	}

	// recupera il mapper dalla sessione passata dal chiamante
	private static RuoloMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(RuoloMapper.class);
	}

	/**
	 * Lookup per id: se il ruolo non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public static Ruolo findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[RuoloRepository] findById - START, id={}", id);
		try {
			Ruolo ruolo = getMapper(sessione).findById(id);
			if (null == ruolo) {
				log.debug("[RuoloRepository] findById - ruolo inesistente con id {}", id);
				throw new EntitaNonTrovataException("Ruolo non trovato con id " + id);
			}
			return ruolo;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del ruolo con id " + id, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public static List<Ruolo> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[RuoloRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei ruoli", eccezione);
		}
	}
}
