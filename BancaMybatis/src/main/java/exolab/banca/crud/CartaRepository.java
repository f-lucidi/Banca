package exolab.banca.crud;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.CartaMapper;
import exolab.banca.model.Carta;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Carta (sola lettura per id).
 *
 * Classe di soli metodi STATICI: NON possiede la SqlSession, che le arriva come
 * PARAMETRO da chi ha aperto la transazione. Non esiste piu' un CRUD standalone
 * della Carta: l'unico uso residuo e' la verifica di esistenza in fase di apertura
 * conto (ContoValidation), che chiama findById.
 */
public final class CartaRepository {
	private static final Logger log = LogManager.getLogger(CartaRepository.class);

	private CartaRepository() {
		// utility class: solo metodi statici, nessuna istanza
	}

	// recupera il mapper dalla sessione passata dal chiamante
	private static CartaMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(CartaMapper.class);
	}

	/**
	 * Lookup per id: se la carta non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public static Carta findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[CartaRepository] findById - START, id={}", id);
		try {
			Carta carta = getMapper(sessione).findById(id);
			if (null == carta) {
				log.debug("[CartaRepository] findById - carta inesistente con id {}", id);
				throw new EntitaNonTrovataException("Carta non trovata con id " + id);
			}
			return carta;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[CartaRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero della carta con id " + id, eccezione);
		}
	}
}
