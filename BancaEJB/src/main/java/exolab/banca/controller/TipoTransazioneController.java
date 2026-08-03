package exolab.banca.controller;

import exolab.banca.controller.interfaces.ITipoTransazioneController;
import java.util.ArrayList;
import java.util.List;


import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.model.TipoTransazione;
import exolab.banca.model.Utente;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Logica di business sui TipoTransazione. TENTACOLO del polipo, ma AUTONOMO sulla
 * lettura dell'elenco: quell'operazione parte e finisce qui, quindi la sessione la
 * gestisce lui e l'endpoint si inietta questo controller invece della testa.
 *
 * DUE tipi di metodi, da non confondere:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #getAllTipiTransazione}):
 * aprono la PROPRIA sessione con getSqlSession() e la chiudono nel finally. Li
 * chiama l'ApiImpl;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es. {@link #findByDescrizione},
 * che serve al bonifico): lavorano sulla sessione di CHI li chiama - tipicamente la
 * testa {@link CommonController}. NON devono MAI usare getSqlSession(): aprirebbero
 * una seconda transazione e l'operazione smetterebbe di essere atomica.</li>
 * </ul>
 */
@Stateful
public class TipoTransazioneController extends SqlSessionHandler implements ITipoTransazioneController {
	private static final Logger log = LogManager.getLogger(TipoTransazioneController.class);

	/**
	 * AUTONOMO: elenco dei tipi per la dashboard cliente (basta essere un utente
	 * noto). Sola lettura: nessun commit.
	 */
	public List<TipoTransazione> getAllTipiTransazione(String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getAllTipiTransazione");
		try {
			// basta essere un utente noto e attivo: autenticazione, nessun controllo di ruolo
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaRuoloEAttivazione(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			return findAll(getSqlSession());
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllTipiTransazione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllTipiTransazione", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllTipiTransazione", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllTipiTransazione");
		}
	}

	/** INTERNO: sessione di chi chiama. */
	public List<TipoTransazione> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<TipoTransazione> listaTipiTransazione = new TipoTransazioneRepository().findAll(sessione);
			log.debug("trovati {}", listaTipiTransazione);
			log.debug("uscita dal metodo findAll");
			return listaTipiTransazione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findAll", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findAll", eccezione);
			throw new BusinessException("Errore durante il recupero dei tipi transazione", eccezione);
		} 
	}

	/**
	 * Lookup per DESCRIZIONE: lo usa l'orchestrazione del BONIFICO nella testa per
	 * risolvere BONIFICO_USCITA e BONIFICO_ENTRATA nei rispettivi id, senza farsi
	 * passare numeri magici dal client.
	 */
	public TipoTransazione findByDescrizione(SqlSession sessione, String descrizione) throws BusinessException {
		log.debug("inizio metodo findByDescrizione, descrizione={}", descrizione);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository().findByDescrizione(sessione,
					descrizione);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findByDescrizione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findByDescrizione", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione", eccezione);
		} finally {
			log.debug("uscita dal metodo findByDescrizione");
		}
	}

	public TipoTransazione findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository().findById(sessione, id);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findById", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione", eccezione);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
