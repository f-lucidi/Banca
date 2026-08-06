package exolab.banca.controller;

import exolab.banca.controller.interfaces.IUtenteController;
import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.UtenteConverter;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.DashboardRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sugli Utenti (DTO al confine, conversione qui). TENTACOLO
 * del polipo, e AUTONOMO su tutte le sue operazioni: nessuna di esse tocca
 * altri aggregati, quindi la sessione la gestisce lui e UtenteApiImpl si
 * inietta questo controller invece della testa.
 *
 * DUE tipi di metodi, da non confondere:
 * <ul>
 * <li>AUTONOMI (senza SqlSession in firma, es. {@link #creaUtente}): aprono la
 * PROPRIA sessione (begin() in scrittura, getSqlSession() in sola lettura),
 * committano in scrittura, chiudono nel finally. Li chiama l'ApiImpl;</li>
 * <li>INTERNI (con SqlSession come PRIMO parametro, es. {@link #findById}):
 * lavorano sulla sessione di CHI li chiama. NON devono MAI usare
 * getSqlSession(): aprirebbero una seconda transazione, e l'operazione di chi
 * li ha chiamati smetterebbe di essere atomica.</li>
 * </ul>
 */
@Stateful
public class UtenteController extends SqlSessionHandler implements IUtenteController {
	private static final Logger log = LogManager.getLogger(UtenteController.class);

//	/**
//	 * AUTONOMO: login. Unica operazione PUBBLICA del progetto - qui il chiamante e'
//	 * anonimo per definizione, quindi niente identifica. Sola lettura.
//	 */
//	public UtenteResponseDTO login(String email, String password) throws BusinessException {
//		log.debug("inizio metodo login (autonomo), email={}", email);
//		try {
//			return login(getSqlSession(), email, password);
//		} catch (BusinessException eccezione) {
//			log.error("errore di business in login", eccezione);
//			throw eccezione;
//		} catch (Exception eccezione) {
//			log.error("errore inatteso in login", eccezione);
//			throw new BusinessException("Errore durante l'operazione login", eccezione);
//		} finally {
//			chiudiInSicurezza();
//			log.debug("uscita dal metodo login (autonomo)");
//		}
//	}

	/** AUTONOMO: creazione riservata all'operatore. Scrittura: commit qui. */
	public UtenteResponseDTO creaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo creaUtente");
		List<String> listaErrori = new ArrayList<>();
		try {
			// creazione riservata all'operatore: autenticazione + ADMIN, PRIMA di begin()
			Utente chiamanteDaVerificare = findByEmail(getSqlSession(), richiestaUtenteDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaOperatore(chiamanteDaVerificare, listaErrori).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", listaErrori));
			} else {
				validazioniUtente(listaErrori, richiestaUtenteDTO);
				begin();
				// converto, inserisco e RICARICO con ruolo/stato dal JOIN (email/cf duplicati
				// -> VIOLAZIONE_VINCOLO 409; ID_RUOLO inesistente/nullo -> 409 sul vincolo FK)
				Utente utenteDaInserire = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
				new UtenteRepository().insert(getSqlSession(), utenteDaInserire);
				Utente utenteRicaricato = new UtenteRepository().findById(getSqlSession(), utenteDaInserire.getId());
				UtenteResponseDTO utenteInserito = UtenteConverter.convertiUtenteInResponse(utenteRicaricato);
				commit();
				return utenteInserito;
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di creaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("creaUtente");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("creaUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("creaUtente");
			throw new BusinessException("Errore durante l'operazione creaUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaUtente");
		}
	}

	/**
	 * Validazioni della CREAZIONE: strutturale PRIMA, poi - solo se pulita - la
	 * sostanziale. Ogni layer col suo check e throw immediato (VALIDAZIONE -> 400),
	 * come eseguiBonifico nel CommonController: se la strutturale trova errori, la
	 * sostanziale (che tocca il DB) NON parte (short-circuit).
	 */
	private void validazioniUtente(List<String> errori, UtenteRequestDTO utenteDTO) throws BusinessException {
		UtenteValidation.validaUtente(utenteDTO, errori);
		if (errori.size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		} else {
			UtenteValidation.validaSostanziale(utenteDTO, getSqlSession(), errori);
		}
		if (errori.size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
	}

	/**
	 * Gemello di {@link #validazioniUtente} per l'AGGIORNAMENTO: identico schema
	 * strutturale -> sostanziale, ma la strutturale e' {@code validaUtenteUpdate}
	 * (id obbligatorio, niente password).
	 */
	private void validazioniUtenteUpdate(List<String> errori, UtenteRequestDTO utenteDTO) throws BusinessException {
		UtenteValidation.validaUtenteUpdate(utenteDTO, errori);
		if (errori.size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		} else {
			UtenteValidation.validaSostanziale(utenteDTO, getSqlSession(), errori);
		}
		if (errori.size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
	}

	/**
	 * AUTONOMO: l'operatore aggiorna chiunque; il cliente solo il PROPRIO profilo
	 * (id del DTO == id del chiamante), altrimenti 403. Scrittura: commit qui.
	 */
	public UtenteResponseDTO aggiornaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaUtente");
		try {
			// il cliente puo' aggiornare solo il PROPRIO profilo (id del DTO == suo id),
			// l'operatore chiunque. Autenticazione + proprieta', PRIMA di begin().
			List<String> erroriAutorizzazione = new ArrayList<>();
			Utente utenteDaVerificare = findByEmail(getSqlSession(), richiestaUtenteDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			if (AutorizzazioneValidator
					.verificaTitolareOOperatore(utenteDaVerificare, richiestaUtenteDTO.getId(), erroriAutorizzazione)
					.size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", erroriAutorizzazione));
			}
			// validazione PRIMA di begin() (come creaUtente): sono letture
			// (getSqlSession in sola lettura), e se fallisce non apriamo una
			// transazione da rollare subito dopo
			List<String> erroriValidazione = new ArrayList<>();
			validazioniUtenteUpdate(erroriValidazione, richiestaUtenteDTO);
			begin();
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			new UtenteRepository().findById(getSqlSession(), richiestaUtenteDTO.getId());
			// converto e aggiorno (la PASSWORD non la tocca il mapper), poi RICARICO con
			// JOIN. email/cf duplicati -> VIOLAZIONE_VINCOLO (409)
			Utente utenteDaAggiornare = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			new UtenteRepository().update(getSqlSession(), utenteDaAggiornare);
			Utente utenteRicaricato = new UtenteRepository().findById(getSqlSession(), richiestaUtenteDTO.getId());
			UtenteResponseDTO utenteAggiornato = UtenteConverter.convertiUtenteInResponse(utenteRicaricato);
			commit();
			return utenteAggiornato;
		} catch (ValidazioneException eccezione) {
			log.error("errore tecnico nella validazione di aggiornaUtemte, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaUtente");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaUtente");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaUtente, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaUtente");
			throw new BusinessException("Errore durante l'operazione aggiornaUtente", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaUtente");
		}
	}

	/**
	 * INTERNO: porta l'utente allo stato indicato (1 attivo / 2 disattivato). Prima
	 * verifica l'esistenza (404 se manca), poi scrive il solo ID_STATO; il commit
	 * lo fa la testa.
	 *
	 * NON e' autonomo, e non lo sara': disattivare un utente trascina anche i suoi
	 * conti, quindi tocca DUE aggregati e l'orchestrazione appartiene alla testa
	 * (vedi {@link CommonController#disattivaUtente}). Qui si fa solo la
	 * parte-utente.
	 */
	public void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("inizio metodo aggiornaStato, id={}, idStato={}", id, idStato);
		try {
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB

			// findById -> Tipo di ritorno: Restituisce un'istanza della classe entità (es.
			// Utente) oppure un Optional<Utente>. Se la ricerca non trova nulla,
			// restituisce null (o Optional.empty()).

			// aggiornaStato -> Tipo di ritorno: Restituisce un numero intero primitivo (int
			// o
			// Integer), oppure un valore booleano (boolean).L'int rappresenta il numero di
			// righe modificate nel database dalla query SQL (es. 1 se l'utente è stato
			// aggiornato, 0 se l'ID non esisteva).Se nel mapper Java/Kotlin il metodo è
			// definito come boolean, MyBatis restituirà true se le righe modificate sono $>
			// 0$, e false altrimenti.In alternativa, il metodo nel Repository può essere
			// definito come void (senza ritornare nulla).

			new UtenteRepository().findById(sessione, id);
			new UtenteRepository().aggiornaStato(sessione, id, idStato);
			log.debug("utente {} portato allo stato {}", id, idStato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaStato", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaStato", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato dell'utente", eccezione);
		} finally {
			log.debug("uscita dal metodo aggiornaStato");
		}
	}

	/**
	 * INTERNO: sessione di chi chiama. Una PAGINA di utenti, ciascuno con il
	 * CONTEGGIO dei suoi conti (numeroConti), calcolato a DB in un colpo solo.
	 *
	 * Serve alla dashboard dell'operatore, che con questo conteggio evita di
	 * caricare i conti di tutti al mount: della riga basta sapere quanti ne ha, e i
	 * conti veri si chiedono quando l'operatore la apre davvero. E' l'UNICO elenco
	 * utenti rimasto: findAll e il suo endpoint getAllUtenti sono stati eliminati
	 * quando la dashboard ha preso il loro posto.
	 *
	 * NON valida offset e limite: lo fa il chiamante prima, con
	 * PaginazioneValidation.
	 */
	public List<UtenteResponseDTO> findPaginaUtenti(SqlSession sessione, Integer offset, Integer limite)
			throws BusinessException {
		log.debug("inizio metodo findPaginaUtenti, offset={}, limite={}", offset, limite);
		try {
			List<Utente> listaUtenti = new DashboardRepository().findPaginaUtenti(sessione, offset, limite);
			log.debug("trovati {} utenti con il conteggio dei conti", listaUtenti.size());
			return UtenteConverter.convertiListaInResponse(listaUtenti);
		} catch (BusinessException eccezione) {
			log.error("errore di business in findPaginaUtenti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findPaginaUtenti", eccezione);
			throw new BusinessException("Errore durante il recupero della pagina di utenti", eccezione);
		} finally {
			log.debug("uscita dal metodo findPaginaUtenti");
		}
	}

	/**
	 * INTERNO: sessione di chi chiama. Quanti utenti in tutto, a prescindere dalla
	 * pagina. Va sempre insieme a {@link #findPaginaUtenti}: e' il numero con cui
	 * il frontend sa quante pagine esistono.
	 */
	public Integer contaUtenti(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo contaUtenti");
		try {
			return new DashboardRepository().contaUtenti(sessione);
		} catch (BusinessException eccezione) {
			log.error("errore di business in contaUtenti", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in contaUtenti", eccezione);
			throw new BusinessException("Errore durante il conteggio degli utenti", eccezione);
		} finally {
			log.debug("uscita dal metodo contaUtenti");
		}
	}

	/**
	 * Lookup per id -> UtenteResponseDTO (col ruolo annidato). Usato dalla testa
	 * per il filtro di autorizzazione, per risolvere il ruolo REALE del chiamante.
	 * Sola lettura. findById del repository lancia EntitaNonTrovataException se
	 * l'id non esiste.
	 */
	public UtenteResponseDTO findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Utente utenteTrovato = new UtenteRepository().findById(sessione, id);
			log.debug("trovato {}", utenteTrovato);
			return UtenteConverter.convertiUtenteInResponse(utenteTrovato);
		} catch (BusinessException eccezione) {
			// include EntitaNonTrovataException (id inesistente): la rilancio INTATTA cosi'
			// la testa/filtro la riconosce e risponde 401
			log.error("errore di business in findById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findById", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente con id " + id, eccezione);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}

	public Utente findByEmail(SqlSession sessione, String email) throws BusinessException {
		log.debug("inizio metodo findByEmail, email={}", email);
		try {
			Utente utenteTrovato = new UtenteRepository().findByEmail(sessione, email);
			log.debug("trovato {}", utenteTrovato);
			return utenteTrovato;
		} catch (BusinessException eccezione) {
			// include EntitaNonTrovataException (id inesistente): la rilancio INTATTA cosi'
			// la testa/filtro la riconosce e risponde 401
			log.error("errore di business in findById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findById", eccezione);
			throw new BusinessException("Errore durante il recupero dell'utente con email " + email, eccezione);
		} finally {
			log.debug("uscita dal metodo findByEmail");
		}
	}

	/**
	 * INTERNO. Login: valida la presenza delle credenziali, legge l'utente per
	 * email, poi delega la congruenza (utente esistente + password corretta +
	 * utente ATTIVO). Le due validazioni ACCUMULANO e ritornano la lista, come
	 * tutte le altre; e' QUI che la lista piena diventa un errore di tipo
	 * CREDENZIALI_NON_VALIDE -> 401, e non una ValidazioneException -> 400. Sola
	 * lettura: nessun commit.
	 *
	 * Il disattivato lo respinge validaCongruenza, con lo STESSO 401 di una
	 * password sbagliata: un messaggio dedicato direbbe a chiunque provi che
	 * quell'account esiste. Chi e' gia' dentro viene fermato altrove, da
	 * identifica.
	 */
	public UtenteResponseDTO login(String email, String password) throws BusinessException {
		log.debug("inizio metodo login, email={}", email);
		List<String> erroriValidazione = new ArrayList<>();
		try {
			// 1) presenza delle credenziali (forma, no DB): lancia da sola (401)
			UtenteValidation.validaCredenziali(email, password, erroriValidazione);
			// 2) congruenza (merito): utente esistente, password giusta, utente attivo
			Utente utenteTrovato = new UtenteRepository().findByEmail(getSqlSession(), email);
			UtenteValidation.validaCongruenza(password, utenteTrovato, erroriValidazione);
			log.debug("login riuscito per {}", email);
			return UtenteConverter.convertiUtenteInResponse(utenteTrovato);
		} catch (BusinessException eccezione) {
			log.error("errore di business in login", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in login", eccezione);
			throw new BusinessException("Errore durante il login", eccezione);
		} finally {
			log.debug("uscita dal metodo login");
		}
	}

}
