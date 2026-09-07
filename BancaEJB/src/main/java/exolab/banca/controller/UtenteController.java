package exolab.banca.controller;

import exolab.banca.controller.interfaces.IUtenteController;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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
import exolab.banca.model.Chiamante;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.RegexCostanti;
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
 * <li>INTERNI (con SqlSession come PRIMO parametro, es.
 * {@link #aggiornaStato}): lavorano sulla sessione di CHI li chiama. NON devono
 * MAI usare getSqlSession(): aprirebbero una seconda transazione, e
 * l'operazione di chi li ha chiamati smetterebbe di essere atomica.</li>
 * </ul>
 */
@Stateful
public class UtenteController extends SqlSessionHandler implements IUtenteController {
	private static final Logger log = LogManager.getLogger(UtenteController.class);

	// metodo di PROVA per lo scheduler: stampa e basta.
	public void stampaTest() {
		System.out.println("(UTENTE-CONTROLLER) metodo di test invocato");
	}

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
			// creazione riservata all'operatore: guard identita' + ruolo ADMIN (lancia da
			// se',
			// PRIMA di begin())
			validazioneChiamanteEOperatore(richiestaUtenteDTO.getCodiceAccount(),
					richiestaUtenteDTO.getEmailChiamante(), listaErrori);
			validazioniUtente(listaErrori, richiestaUtenteDTO);
			begin();
			// converto, inserisco e RICARICO con ruolo/stato dal JOIN (email/cf duplicati
			// -> VIOLAZIONE_VINCOLO 409; ID_RUOLO inesistente/nullo -> 409 sul vincolo FK)
			Utente utenteDaInserire = UtenteConverter.convertiRichiestaInUtente(richiestaUtenteDTO);
			// CODICE ACCOUNT deciso dal SERVER, come il RUM del mandato (e la
			// dataMovimento):
			// generato dal CF gia' validato, mai preso dal client. L'UNIQUE a DB e' la rete
			// di
			// sicurezza; una collisione qui emerge come VIOLAZIONE_VINCOLO (409) dal
			// repository.
			utenteDaInserire.setCodiceAccount(generaCodiceAccount(utenteDaInserire.getCf()));
			new UtenteRepository().insert(getSqlSession(), utenteDaInserire);
			Utente utenteRicaricato = new UtenteRepository().findById(getSqlSession(), utenteDaInserire.getId());
			UtenteResponseDTO utenteInserito = UtenteConverter.convertiUtenteInResponse(utenteRicaricato);
			commit();
			return utenteInserito;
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
	 * Guard d'IDENTITA' + PROPRIETA' per le operazioni su un utente BERSAGLIO
	 * ({@code idTitolare}): valida sintatticamente il chiamante (codice+email ->
	 * 400 col validatore UNICO condiviso), lo risolve col cross-check
	 * ({@code identificaChiamante}), verifica che sia ATTIVO (403) e che sia il
	 * TITOLARE del bersaglio o un OPERATORE (403). Accumula in {@code errori} (la
	 * lista del chiamante) e lancia al PRIMO gate fallito, sempre PRIMA di begin().
	 * E' un guard: non ritorna il {@link Chiamante}, che a valle non serve. Lascia
	 * PROPAGARE: il try/catch con rollback e' del metodo-endpoint chiamante.
	 */
	private void validazioneChiamanteETitolare(String codiceAccount, String emailChiamante, Integer idTitolare,
			List<String> errori) throws BusinessException {
		if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, errori).size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		} else {
			Chiamante utenteDaVerificare = identificaChiamante(getSqlSession(), codiceAccount.trim(),
					emailChiamante.trim());
			if (AutorizzazioneValidator.verificaChiamanteAttivo(utenteDaVerificare, errori).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", errori));
			} else if (AutorizzazioneValidator.verificaTitolareOOperatore(utenteDaVerificare, idTitolare, errori)
					.size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", errori));
			}
		}
	}

	/**
	 * Guard d'IDENTITA' + RUOLO OPERATORE per le operazioni riservate all'operatore
	 * (es. {@code creaUtente}): valida sintatticamente il chiamante (codice+email
	 * -> 400 col validatore UNICO condiviso), lo risolve col cross-check
	 * ({@code identificaChiamante}) e verifica che sia un OPERATORE attivo (403).
	 * Gemello di {@link #validazioneChiamanteETitolare} per i casi senza
	 * bersaglio/proprieta'. Lascia PROPAGARE: il try/catch con rollback e' del
	 * metodo-endpoint chiamante.
	 */
	private void validazioneChiamanteEOperatore(String codiceAccount, String emailChiamante, List<String> errori)
			throws BusinessException {
		if (UtenteValidation.validaSintatticaIdentitaChiamante(codiceAccount, emailChiamante, errori).size() > 0) {
			throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
		}
		Chiamante chiamanteDaVerificare = identificaChiamante(getSqlSession(), codiceAccount.trim(),
				emailChiamante.trim());
		if (AutorizzazioneValidator.verificaOperatore(chiamanteDaVerificare, errori).size() > 0) {
			throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", errori));
		}
	}

	/**
	 * CODICE ACCOUNT univoco, generato dal SERVER alla creazione: gemello di
	 * {@code MandatoController.generaRum}.
	 * {@link RegexCostanti#CODICE_ACCOUNT_PREFISSO} + 14 cifre derivate dal CF
	 * (SHA-256 -> intero positivo -> mod 10^14). Il prefisso viene dalla SORGENTE
	 * UNICA condivisa con la regex {@link RegexCostanti#CODICE_ACCOUNT}, cosi'
	 * generatore e validazione non divergono.
	 *
	 * Derivazione dal CF PROVVISORIA (dati di studio): essendo deterministica e
	 * senza segreto e' ricalcolabile da chi conosce l'algoritmo. La versione
	 * definitiva usera' HMAC + pepper segreto (letto dalla config, fuori dal repo):
	 * bastera' sostituire il corpo di questo metodo, il resto - formato, colonna,
	 * insert - resta identico.
	 */
	private String generaCodiceAccount(String cf) throws BusinessException {
		log.debug("inizio metodo generaCodiceAccount");
		try {
			// MessageDigest class provides applications the functionality of a message
			// digest algorithm, such as SHA-1 or SHA-256. Message digests are secure
			// one-way hash functions that take arbitrary-sized data and output a
			// fixed-length hash value.
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(cf.trim().toUpperCase().getBytes(StandardCharsets.US_ASCII));
			// intero POSITIVO dal digest (signum 1), poi le ultime 14 cifre decimali
			long cifre = new BigInteger(1, digest).mod(BigInteger.TEN.pow(14)).longValue();
			return RegexCostanti.CODICE_ACCOUNT_PREFISSO + String.format("%014d", cifre);
		} catch (Exception eccezione) {
			log.error("errore tecnico in generaCodiceAccount", eccezione);
			throw new BusinessException("Errore durante la generazione del codice account", eccezione);
		}
	}

	/**
	 * AUTONOMO: l'operatore aggiorna chiunque; il cliente solo il PROPRIO profilo
	 * (id del DTO == id del chiamante), altrimenti 403. Scrittura: commit qui.
	 */
	public UtenteResponseDTO aggiornaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaUtente");
		try {
			List<String> erroriValidazione = new ArrayList<>();
			List<String> erroriAutorizzazione = new ArrayList<>();
			// identita' + PROPRIETA' (400/403): il cliente aggiorna solo il PROPRIO profilo
			// (id del DTO == suo id), l'operatore chiunque. Guard che lancia da se', PRIMA
			// di begin().
			validazioneChiamanteETitolare(richiestaUtenteDTO.getCodiceAccount(), richiestaUtenteDTO.getEmailChiamante(),
					richiestaUtenteDTO.getId(), erroriAutorizzazione);
			// validazione PRIMA di begin() (come creaUtente): sono letture (getSqlSession
			// in
			// sola lettura), e se fallisce non apriamo una transazione da rollare subito
			// dopo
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
		}
	}

	/**
	 * IDENTIFICAZIONE del chiamante per CODICE ACCOUNT, con congruenza dell'email:
	 * il path a codice per risolvere il chiamante. Il controller avvolge il
	 * repository, invece di lasciare che le teste chiamino il repo direttamente.
	 * Delega al lookup PROIETTATO
	 * {@link UtenteRepository#findChiamanteByCodiceAccountEmail}
	 * ({@code WHERE codice_account = ? AND email = ?}): ritorna il
	 * {@link Chiamante} (id, ruolo, stato) SOLO se codice ed email sono dello
	 * STESSO utente, altrimenti {@code null} (opaco). Niente PII, niente password.
	 * Sola lettura sulla sessione di chi chiama.
	 */
	public Chiamante identificaChiamante(SqlSession sessione, String codiceAccount, String email)
			throws BusinessException {
		log.debug("inizio metodo identificaChiamante, codiceAccount={}", codiceAccount);
		try {
			Chiamante chiamante = new UtenteRepository().findChiamanteByCodiceAccountEmail(sessione, codiceAccount,
					email);
			log.debug("identificato {}", chiamante);
			return chiamante;
		} catch (BusinessException eccezione) {
			log.error("errore di business in identificaChiamante", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in identificaChiamante", eccezione);
			throw new BusinessException("Errore durante l'identificazione del chiamante", eccezione);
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
