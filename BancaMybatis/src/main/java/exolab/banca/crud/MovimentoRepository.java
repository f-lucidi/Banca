package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.MovimentoMapper;
import exolab.banca.model.Movimento;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Movimento.
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione (la testa CommonController).
 * L'oggetto e' senza stato; lo si istanzia al volo. Solo le operazioni previste:
 * insert (create), delete (storno) e findById (rilettura post-insert e caricamento
 * per storno).
 */
public class MovimentoRepository {
	private static final Logger log = LogManager.getLogger(MovimentoRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private MovimentoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(MovimentoMapper.class);
	}

	/**
	 * Lookup per id: se il movimento non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Movimento findById(SqlSession sessione, Integer id) throws BusinessException {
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
	/** Elenco completo (estratto conto). Gli errori tecnici diventano BusinessException (500). */
	public List<Movimento> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[MovimentoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei movimenti", eccezione);
		}
	}

	public Movimento insert(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] insert - START, movimento={}", movimento);
		try {
			getMapper(sessione).insert(movimento);
			log.debug("[MovimentoRepository] insert - OK");
			return movimento;
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante il salvataggio del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del movimento", eccezione);
		}
	}

	/** Elimina il movimento per id. */
	public void delete(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] delete - START, id={}", id);
		try {
			getMapper(sessione).delete(id);
			log.debug("[MovimentoRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] delete - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Violazione di vincolo durante l'eliminazione del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		}
	}
}
