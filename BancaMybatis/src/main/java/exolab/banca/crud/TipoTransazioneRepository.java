package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.TipoTransazioneMapper;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' TipoTransazione (sola lettura).
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione (la testa CommonController).
 * L'oggetto e' senza stato; lo si istanzia al volo. La LETTURA mappa gli errori
 * tecnici -> BusinessException (500).
 */
public class TipoTransazioneRepository {
	private static final Logger log = LogManager.getLogger(TipoTransazioneRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private TipoTransazioneMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(TipoTransazioneMapper.class);
	}

	/**
	 * Lookup per id: se il tipo transazione non esiste LANCIA
	 * EntitaNonTrovataException (404). Gli errori tecnici diventano BusinessException (500).
	 */
	public TipoTransazione findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[TipoTransazioneRepository] findById - START, id={}", id);
		try {
			TipoTransazione tipoTransazione = getMapper(sessione).findById(id);
			if (null == tipoTransazione) {
				log.debug("[TipoTransazioneRepository] findById - tipo transazione inesistente con id {}", id);
				throw new EntitaNonTrovataException("Tipo transazione non trovato con id " + id);
			}
			return tipoTransazione;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione con id " + id, eccezione);
		}
	}

	/**
	 * Lookup per descrizione: serve al bonifico, che risolve da se' BONIFICO_USCITA e
	 * BONIFICO_ENTRATA invece di farsi passare gli id dal client. Se il tipo non esiste
	 * a DB LANCIA EntitaNonTrovataException (tabella di lookup incompleta -> errore).
	 */
	public TipoTransazione findByDescrizione(SqlSession sessione, String descrizione) throws BusinessException {
		log.debug("[TipoTransazioneRepository] findByDescrizione - START, descrizione={}", descrizione);
		try {
			TipoTransazione tipoTransazione = getMapper(sessione).findByDescrizione(descrizione);
			if (null == tipoTransazione) {
				log.debug("[TipoTransazioneRepository] findByDescrizione - tipo inesistente: {}", descrizione);
				throw new EntitaNonTrovataException("Tipo transazione non trovato con descrizione " + descrizione);
			}
			return tipoTransazione;
		} catch (BusinessException eccezione) {
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] findByDescrizione - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione " + descrizione, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<TipoTransazione> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[TipoTransazioneRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei tipi transazione", eccezione);
		}
	}
}
