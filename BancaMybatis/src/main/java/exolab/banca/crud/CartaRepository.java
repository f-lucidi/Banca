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
 * Non esiste piu' un CRUD standalone della Carta: l'unico uso residuo e' la
 * verifica di esistenza in fase di apertura conto (ContoValidation), che chiama
 * findById. NON gestisce la transazione: la SqlSession dell'operazione arriva dal
 * costruttore. La LETTURA mappa gli errori tecnici -> BusinessException (500).
 */
public class CartaRepository {
	private static final Logger log = LogManager.getLogger(CartaRepository.class);

	// sessione dell'operazione in corso, condivisa con il Controller che l'ha aperta
	private final SqlSession sqlSession;

	public CartaRepository(SqlSession sqlSession) {
		this.sqlSession = sqlSession;
	}

	// recupera il mapper dalla sessione dell'operazione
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
}
