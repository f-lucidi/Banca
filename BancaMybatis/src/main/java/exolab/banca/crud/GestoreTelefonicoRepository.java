package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.GestoreTelefonicoMapper;
import exolab.banca.model.GestoreTelefonico;
import exolab.banca.utility.errors.BusinessException;

/**
 * Repository dell'entita' GestoreTelefonico (sola lettura).
 *
 * NON possiede la SqlSession: arriva come PARAMETRO da chi ha aperto la sessione (la
 * testa CommonController). Oggetto senza stato, istanziato al volo. La LETTURA mappa
 * gli errori tecnici -> BusinessException (500). Stesso stampo di
 * {@link TipoTransazioneRepository}.
 */
public class GestoreTelefonicoRepository {
	private static final Logger log = LogManager.getLogger(GestoreTelefonicoRepository.class);

	private GestoreTelefonicoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(GestoreTelefonicoMapper.class);
	}

	/** Elenco completo dei gestori. Gli errori tecnici diventano BusinessException (500). */
	public List<GestoreTelefonico> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[GestoreTelefonicoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[GestoreTelefonicoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei gestori telefonici", eccezione);
		}
	}
}
