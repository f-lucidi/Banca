package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.RuoloMapper;
import exolab.banca.model.Ruolo;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' Ruolo.
 *
 * NON gestisce la transazione (di quello si occupa {@link SqlSessionHandler}, che
 * il Controller estende): la SqlSession dell'operazione arriva dal costruttore.
 * Come BaseCrud di Libreria: le SCRITTURE catturano la PersistenceException
 * (violazione di vincolo unico/FK/NOT NULL) -> ViolazioneVincoloException (409),
 * il resto -> BusinessException (500); le LETTURE -> BusinessException (500).
 * Logging sullo stesso schema di BaseCrud (START / OK / VINCOLO / ERRORE).
 */
public class RuoloRepository {
	private static final Logger log = LogManager.getLogger(RuoloRepository.class);

	// sessione dell'operazione in corso, condivisa con il Controller che l'ha aperta
	private final SqlSession sqlSession;

	public RuoloRepository(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	// recupera il mapper dalla sessione dell'operazione
	private RuoloMapper getMapper() {
		return sqlSession.getMapper(RuoloMapper.class);
	}

	/**
	 * Lookup per id: se il ruolo non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Ruolo findById(Integer id) throws BusinessException {
		log.debug("[RuoloRepository] findById - START, id={}", id);
		try {
			Ruolo ruolo = getMapper().findById(id);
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
	public List<Ruolo> findAll() throws BusinessException {
		log.debug("[RuoloRepository] findAll - START");
		try {
			return getMapper().findAll();
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei ruoli", eccezione);
		}
	}

	/**
	 * Inserisce il ruolo e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public Ruolo insert(Ruolo ruolo) throws BusinessException {
		log.debug("[RuoloRepository] insert - START, ruolo={}", ruolo);
		try {
			getMapper().insert(ruolo);
			log.debug("[RuoloRepository] insert - OK");
			return ruolo;
		} catch (PersistenceException eccezione) {
			log.error("[RuoloRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante il salvataggio del ruolo", eccezione);
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del ruolo", eccezione);
		}
	}

	/** Aggiorna il ruolo (gia' modificato dal chiamante) e lo ritorna. */
	public Ruolo update(Ruolo ruolo) throws BusinessException {
		log.debug("[RuoloRepository] update - START, ruolo={}", ruolo);
		try {
			getMapper().update(ruolo);
			log.debug("[RuoloRepository] update - OK");
			return ruolo;
		} catch (PersistenceException eccezione) {
			log.error("[RuoloRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento del ruolo", eccezione);
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del ruolo", eccezione);
		}
	}

	/** Elimina il ruolo per id. */
	public void delete(Integer id) throws BusinessException {
		log.debug("[RuoloRepository] delete - START, id={}", id);
		try {
			getMapper().delete(id);
			log.debug("[RuoloRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[RuoloRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione del ruolo", eccezione);
		} catch (Exception eccezione) {
			log.error("[RuoloRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del ruolo", eccezione);
		}
	}
}
