package exolab.banca.controller;

import exolab.banca.controller.interfaces.IRuoloController;
import java.util.ArrayList;
import java.util.List;


import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.crud.RuoloRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Ruolo;
import exolab.banca.model.Utente;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Logica di business sui Ruoli. TENTACOLO del polipo, ma AUTONOMO: l'operazione
 * (una sola lettura) parte e finisce qui, quindi la sessione la gestisce lui e
 * l'endpoint si inietta questo controller invece della testa.
 *
 * DUE tipi di metodi, da non confondere:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #getAllRuoli}): aprono la
 * PROPRIA sessione con getSqlSession() e la chiudono nel finally. Li chiama
 * l'ApiImpl;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es. {@link #findAll}): lavorano
 * sulla sessione di CHI li chiama - tipicamente la testa {@link CommonController}
 * durante un'orchestrazione. NON devono MAI usare getSqlSession(): aprirebbero una
 * seconda transazione e l'operazione smetterebbe di essere atomica.</li>
 * </ul>
 */
@Stateful
public class RuoloController extends SqlSessionHandler implements IRuoloController {
	private static final Logger log = LogManager.getLogger(RuoloController.class);

	/**
	 * AUTONOMO: elenco dei ruoli per le form (serve anche al cliente, quindi basta
	 * essere un utente noto). Sola lettura: nessun commit.
	 */
	public List<Ruolo> getAllRuoli(String emailChiamante) throws BusinessException {
		log.debug("inizio metodo getAllRuoli");
		try {
			// basta essere un utente noto e attivo: autenticazione, nessun controllo di ruolo
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = new UtenteController().findByEmail(getSqlSession(), emailChiamante.trim());
			if (AutorizzazioneValidator.verificaRuoloEAttivazione(utenteDaVerificare, erroriAutorizzazione).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			return new RuoloRepository().findAll(getSqlSession());
		} catch (BusinessException eccezione) {
			log.error("errore di business in getAllRuoli", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in getAllRuoli", eccezione);
			throw new BusinessException("Errore durante l'operazione getAllRuoli", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo getAllRuoli");
		}
	}

	/**
	 * Lookup per id. Il RuoloRepository lancia EntitaNonTrovataException (404) se l'id
	 * non esiste.
	 */
	public Ruolo findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Ruolo ruoloTrovato = new RuoloRepository().findById(sessione, id);
			log.debug("trovato {}", ruoloTrovato);
			return ruoloTrovato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findById", eccezione);
			throw new BusinessException("Errore durante il recupero del ruolo", eccezione);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
