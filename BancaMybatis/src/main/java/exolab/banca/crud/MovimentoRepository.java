package exolab.banca.crud;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.MovimentoMapper;
import exolab.banca.model.Movimento;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' Movimento.
 *
 * Classe di soli metodi STATICI: NON possiede la SqlSession, che le arriva come
 * PARAMETRO da chi ha aperto la transazione (la testa CommonController). Nessuno
 * stato d'istanza, nessun costruttore. Solo le operazioni previste: insert (create),
 * delete (storno) e findById (rilettura post-insert e caricamento per storno).
 */
public final class MovimentoRepository {
	private static final Logger log = LogManager.getLogger(MovimentoRepository.class);

	private MovimentoRepository() {
		// utility class: solo metodi statici, nessuna istanza
	}

	// recupera il mapper dalla sessione passata dal chiamante
	private static MovimentoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(MovimentoMapper.class);
	}

	/**
	 * Lookup per id: se il movimento non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public static Movimento findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] findById - START, id={}", id);
		try {
			Movimento movimento = getMapper(sessione).findById(id);
			if (null == movimento) {
				log.debug("[MovimentoRepository] findById - movimento inesistente con id {}", id);
				throw new EntitaNonTrovataException("Movimento non trovato con id " + id);
			}
			return movimento;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del movimento con id " + id, eccezione);
		}
	}

	/**
	 * Inserisce il movimento e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public static Movimento insert(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] insert - START, movimento={}", movimento);
		try {
			getMapper(sessione).insert(movimento);
			log.debug("[MovimentoRepository] insert - OK");
			return movimento;
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante il salvataggio del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del movimento", eccezione);
		}
	}

	/** Elimina il movimento per id. */
	public static void delete(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] delete - START, id={}", id);
		try {
			getMapper(sessione).delete(id);
			log.debug("[MovimentoRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		}
	}
}
