package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.StatoMapper;
import exolab.banca.model.Stato;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Stato (tipologica, sola lettura).
 *
 * NON possiede la SqlSession: NON e' un campo. La sessione arriva come PARAMETRO
 * ai metodi da chi ha aperto la transazione. L'oggetto e' quindi senza stato; lo
 * si istanzia al volo (new StatoRepository()). La LETTURA mappa gli errori
 * tecnici -> BusinessException (500).
 */
public class StatoRepository {
	private static final Logger log = LogManager.getLogger(StatoRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private StatoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(StatoMapper.class);
	}

	/**
	 * Lookup per id: se lo stato non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Stato findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[StatoRepository] findById - START, id={}", id);
		try {
			Stato stato = getMapper(sessione).findById(id);
			if (null == stato) {
				log.debug("[StatoRepository] findById - stato inesistente con id {}", id);
				throw new EntitaNonTrovataException("Stato non trovato con id " + id);
			}
			return stato;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[StatoRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dello stato con id " + id, eccezione);
		}
	}

	/** Elenco completo. Gli errori tecnici diventano BusinessException (500). */
	public List<Stato> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[StatoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[StatoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero degli stati", eccezione);
		}
	}
}
