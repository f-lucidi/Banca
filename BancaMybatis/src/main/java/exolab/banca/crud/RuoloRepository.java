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
}
