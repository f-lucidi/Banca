package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.TipoTransazioneMapper;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' TipoTransazione.
 *
 * NON gestisce la transazione (di quello si occupa {@link SqlSessionHandler}, che
 * il Controller estende): la SqlSession dell'operazione arriva dal costruttore.
 * Come BaseCrud di Libreria: le SCRITTURE catturano la PersistenceException
 * (violazione di vincolo unico/FK/NOT NULL) -> ViolazioneVincoloException (409),
 * il resto -> BusinessException (500); le LETTURE -> BusinessException (500).
 * Logging sullo stesso schema di BaseCrud (START / OK / VINCOLO / ERRORE).
 */
public class TipoTransazioneRepository {
	private static final Logger log = LogManager.getLogger(TipoTransazioneRepository.class);

	// sessione dell'operazione in corso, condivisa con il Controller che l'ha aperta
	private final SqlSession sqlSession;

	public TipoTransazioneRepository(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	// recupera il mapper dalla sessione dell'operazione
	private TipoTransazioneMapper getMapper() {
		return sqlSession.getMapper(TipoTransazioneMapper.class);
	}

	/**
	 * Lookup per id: se il tipo transazione non esiste LANCIA
	 * EntitaNonTrovataException (404). Gli errori tecnici diventano BusinessException (500).
	 */
	public TipoTransazione findById(Integer id) throws BusinessException {
		log.debug("[TipoTransazioneRepository] findById - START, id={}", id);
		try {
			TipoTransazione tipoTransazione = getMapper().findById(id);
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

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<TipoTransazione> findAll() throws BusinessException {
		log.debug("[TipoTransazioneRepository] findAll - START");
		try {
			return getMapper().findAll();
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei tipi transazione", eccezione);
		}
	}

	/**
	 * Inserisce il tipo transazione e lo ritorna. Con useGeneratedKeys nel mapper
	 * XML l'id generato viene valorizzato sull'oggetto passato.
	 */
	public TipoTransazione insert(TipoTransazione tipoTransazione) throws BusinessException {
		log.debug("[TipoTransazioneRepository] insert - START, tipoTransazione={}", tipoTransazione);
		try {
			getMapper().insert(tipoTransazione);
			log.debug("[TipoTransazioneRepository] insert - OK");
			return tipoTransazione;
		} catch (PersistenceException eccezione) {
			log.error("[TipoTransazioneRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException(
					"Violazione di vincolo durante il salvataggio del tipo transazione", eccezione);
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del tipo transazione", eccezione);
		}
	}

	/** Aggiorna il tipo transazione (gia' modificato dal chiamante) e lo ritorna. */
	public TipoTransazione update(TipoTransazione tipoTransazione) throws BusinessException {
		log.debug("[TipoTransazioneRepository] update - START, tipoTransazione={}", tipoTransazione);
		try {
			getMapper().update(tipoTransazione);
			log.debug("[TipoTransazioneRepository] update - OK");
			return tipoTransazione;
		} catch (PersistenceException eccezione) {
			log.error("[TipoTransazioneRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException(
					"Violazione di vincolo durante l'aggiornamento del tipo transazione", eccezione);
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del tipo transazione", eccezione);
		}
	}

	/** Elimina il tipo transazione per id. */
	public void delete(Integer id) throws BusinessException {
		log.debug("[TipoTransazioneRepository] delete - START, id={}", id);
		try {
			getMapper().delete(id);
			log.debug("[TipoTransazioneRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[TipoTransazioneRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException(
					"Violazione di vincolo durante l'eliminazione del tipo transazione", eccezione);
		} catch (Exception eccezione) {
			log.error("[TipoTransazioneRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del tipo transazione", eccezione);
		}
	}
}
