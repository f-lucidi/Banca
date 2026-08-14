package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.TaglioRicaricaMapper;
import exolab.banca.model.TaglioRicarica;
import exolab.banca.utility.errors.BusinessException;

/**
 * Repository dell'entita' TaglioRicarica (sola lettura).
 *
 * NON possiede la SqlSession: arriva come PARAMETRO da chi ha aperto la sessione (la
 * testa CommonController). Oggetto senza stato, istanziato al volo. La LETTURA mappa
 * gli errori tecnici -> BusinessException (500). Stesso stampo di
 * {@link TipoTransazioneRepository}.
 */
public class TaglioRicaricaRepository {
	private static final Logger log = LogManager.getLogger(TaglioRicaricaRepository.class);

	private TaglioRicaricaMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(TaglioRicaricaMapper.class);
	}

	/** Elenco completo dei tagli. Gli errori tecnici diventano BusinessException (500). */
	public List<TaglioRicarica> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[TaglioRicaricaRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[TaglioRicaricaRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei tagli di ricarica", eccezione);
		}
	}
}
