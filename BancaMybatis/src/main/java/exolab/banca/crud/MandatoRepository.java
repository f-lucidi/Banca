package exolab.banca.crud;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.MandatoMapper;
import exolab.banca.model.Mandato;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Repository dell'entita' Mandato.
 *
 * NON possiede la SqlSession: arriva come PARAMETRO da chi ha aperto la
 * transazione. Senza stato, si istanzia al volo come CartaRepository.
 */
public class MandatoRepository {
	private static final Logger log = LogManager.getLogger(MandatoRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private MandatoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(MandatoMapper.class);
	}

	/**
	 * Inserisce il mandato e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato. RUM e' UNIQUE: un duplicato
	 * diventa PersistenceException -> VIOLAZIONE_VINCOLO (409), come l'insert
	 * carta.
	 */
	public Mandato insert(SqlSession sessione, Mandato mandato) throws BusinessException {
		log.debug("[MandatoRepository] insert - START, rum={}", mandato.getRum());
		try {
			getMapper(sessione).insert(mandato);
			log.debug("[MandatoRepository] insert - OK, id={}", mandato.getId());
			return mandato;
		} catch (PersistenceException eccezione) {
			log.error("[MandatoRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante il salvataggio del mandato", eccezione);
		} catch (Exception eccezione) {
			log.error("[MandatoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del mandato", eccezione);
		}
	}

	/**
	 * Lookup per RUM, entrypoint dell'addebito mensile. Come findById/findByIban,
	 * sul non trovato LANCIA EntitaNonTrovataException (404): il RUM e' un UUID
	 * generato da noi, impraticabile da indovinare, quindi il 404 non fa da oracolo
	 * come sarebbe per un numero carta. Gli errori tecnici diventano
	 * BusinessException (500).
	 */
	public Mandato findByRum(SqlSession sessione, String rum) throws BusinessException {
		log.debug("[MandatoRepository] findByRum - START, rum={}", rum);
		try {
			Mandato mandato = getMapper(sessione).findByRum(rum);
			if (null == mandato) {
				log.debug("[MandatoRepository] findByRum - mandato inesistente con rum {}", rum);
				throw new EntitaNonTrovataException("Mandato non trovato con rum " + rum);
			} else {
				return mandato;
			}
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore
			// tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[MandatoRepository] findByRum - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del mandato", eccezione);
		}
	}

	/**
	 * Aggiorna il SOLO stato del mandato individuato per RUM. Gemello di
	 * ContoRepository.aggiornaStato: non possiede la sessione, la riceve dal
	 * chiamante che ha aperto la transazione. Gli errori tecnici diventano
	 * BusinessException (500).
	 */
	public void aggiornaStato(SqlSession sessione, String rum, Integer idStato) throws BusinessException {
		log.debug("[MandatoRepository] aggiornaStato - START, rum={}, idStato={}", rum, idStato);
		try {
			getMapper(sessione).aggiornaStato(rum, idStato);
			log.debug("[MandatoRepository] aggiornaStato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MandatoRepository] aggiornaStato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'aggiornamento dello stato del mandato", eccezione);
		} catch (Exception eccezione) {
			log.error("[MandatoRepository] aggiornaStato - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato del mandato", eccezione);
		}
	}

}