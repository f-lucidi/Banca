package exolab.banca.crud;

import java.util.List;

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
 * NON gestisce la transazione (di quello si occupa {@link SqlSessionHandler}, che
 * il Controller estende): la SqlSession dell'operazione arriva dal costruttore.
 * Come BaseCrud di Libreria: le SCRITTURE catturano la PersistenceException
 * (violazione di vincolo unico/FK/NOT NULL) -> ViolazioneVincoloException (409),
 * il resto -> BusinessException (500); le LETTURE -> BusinessException (500).
 * Logging sullo stesso schema di BaseCrud (START / OK / VINCOLO / ERRORE).
 */
public class MovimentoRepository {
	private static final Logger log = LogManager.getLogger(MovimentoRepository.class);

	// sessione dell'operazione in corso, condivisa con il Controller che l'ha aperta
	private final SqlSession sqlSession;

	public MovimentoRepository(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	// recupera il mapper dalla sessione dell'operazione
	private MovimentoMapper getMapper() {
		return sqlSession.getMapper(MovimentoMapper.class);
	}

	/**
	 * Lookup per id: se il movimento non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Movimento findById(Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] findById - START, id={}", id);
		try {
			Movimento movimento = getMapper().findById(id);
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

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<Movimento> findAll() throws BusinessException {
		log.debug("[MovimentoRepository] findAll - START");
		try {
			return getMapper().findAll();
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei movimenti", eccezione);
		}
	}

	/**
	 * Inserisce il movimento e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public Movimento insert(Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] insert - START, movimento={}", movimento);
		try {
			getMapper().insert(movimento);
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

	/** Aggiorna il movimento (in pratica la sola causale) e lo ritorna. */
	public Movimento update(Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] update - START, movimento={}", movimento);
		try {
			getMapper().update(movimento);
			log.debug("[MovimentoRepository] update - OK");
			return movimento;
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento del movimento",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento del movimento", eccezione);
		}
	}

	/** Elimina il movimento per id. */
	public void delete(Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] delete - START, id={}", id);
		try {
			getMapper().delete(id);
			log.debug("[MovimentoRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione del movimento",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		}
	}
}
