package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.CartaMapper;
import exolab.banca.model.Carta;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Repository dell'entita' Carta.
 *
 * NON gestisce la transazione (di quello si occupa {@link SqlSessionHandler},
 * che il Controller estende): la SqlSession dell'operazione arriva dal
 * costruttore. Come BaseCrud di Libreria: le SCRITTURE catturano la
 * PersistenceException (violazione di vincolo unico/FK/NOT NULL) ->
 * ViolazioneVincoloException (409), il resto -> BusinessException (500); le
 * LETTURE -> BusinessException (500). Logging sullo stesso schema di BaseCrud
 * (START / OK / VINCOLO / ERRORE).
 */
public class CartaRepository {
	private static final Logger log = LogManager.getLogger(CartaRepository.class);

	// sessione dell'operazione in corso, condivisa con il Controller che l'ha
	// aperta

	// sposta la gestione del ciclo di vita a livello controller
	private final SqlSession sqlSession;

	public CartaRepository(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	// recupera il mapper dalla sessione dell'operazione
	// overkill
	private CartaMapper getMapper() {
		return sqlSession.getMapper(CartaMapper.class);
	}

	/**
	 * Lookup per id: se la carta non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Carta findById(Integer id) throws BusinessException {
		log.debug("[CartaRepository] findById - START, id={}", id);
		try {
			Carta carta = getMapper().findById(id);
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

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<Carta> findAll() throws BusinessException {
		log.debug("[CartaRepository] findAll - START");
		try {
			return getMapper().findAll();
		} catch (Exception eccezione) {
			log.error("[CartaRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero delle carte", eccezione);
		}
	}

	/**
	 * Inserisce la carta e la ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	public Carta insert(Carta carta) throws BusinessException {
		log.debug("[CartaRepository] insert - START, carta={}", carta);
		try {
			getMapper().insert(carta);
			log.debug("[CartaRepository] insert - OK");
			return carta;
		} catch (PersistenceException eccezione) {
			log.error("[CartaRepository] insert - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante il salvataggio della carta", eccezione);
		} catch (Exception eccezione) {
			log.error("[CartaRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio della carta", eccezione);
		}
	}

	/** Aggiorna la carta (gia' modificata dal chiamante) e la ritorna. */
	public Carta update(Carta carta) throws BusinessException {
		log.debug("[CartaRepository] update - START, carta={}", carta);
		try {
			getMapper().update(carta);
			log.debug("[CartaRepository] update - OK");
			return carta;
		} catch (PersistenceException eccezione) {
			log.error("[CartaRepository] update - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'aggiornamento della carta",
					eccezione);
		} catch (Exception eccezione) {
			log.error("[CartaRepository] update - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento della carta", eccezione);
		}
	}

	/** Elimina la carta per id. */
	public void delete(Integer id) throws BusinessException {
		log.debug("[CartaRepository] delete - START, id={}", id);
		try {
			getMapper().delete(id);
			log.debug("[CartaRepository] delete - OK");
		} catch (PersistenceException eccezione) {
			log.error("[CartaRepository] delete - VINCOLO", eccezione);
			throw new ViolazioneVincoloException("Violazione di vincolo durante l'eliminazione della carta", eccezione);
		} catch (Exception eccezione) {
			log.error("[CartaRepository] delete - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione della carta", eccezione);
		}
	}
}
