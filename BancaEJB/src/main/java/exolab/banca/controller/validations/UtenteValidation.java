package exolab.banca.controller.validations;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.RuoloRepository;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione della richiesta di Utente. Schema di Libreria:
 * <ul>
 * <li>{@link #validaUtente} - CREATE: campi comuni + password + data di nascita
 * (create-only, come la password);</li>
 * <li>{@link #validaUtenteUpdate} - UPDATE: id obbligatorio + campi comuni,
 * SENZA password (in update la password non si tocca);</li>
 * <li>{@link #validaSostanziale} - esistenza a DB del ruolo.</li>
 * </ul>
 * Tutte RICEVONO dal chiamante la lista degli errori gia' inizializzata, vi
 * ACCUMULANO dentro e in fondo al metodo LANCIANO da sole: il controller non fa
 * nessun {@code isEmpty()}. Cambia solo la NATURA dell'errore:
 * <ul>
 * <li>le tre delle ANAGRAFICHE ({@link #validaUtente}, {@link #validaUtenteUpdate},
 * {@link #validaSostanziale}) lanciano {@link ValidazioneException} -> 400: i dati
 * mandati sono sbagliati;</li>
 * <li>le due del LOGIN ({@link #validaCredenziali}, {@link #validaCongruenza})
 * lanciano CREDENZIALI_NON_VALIDE -> 401, con lo stesso messaggio uniforme, per non
 * rivelare quali email siano registrate.</li>
 * </ul>
 * Il throw sta SEMPRE in fondo al metodo, sugli errori completi, mai al primo
 * campo sbagliato: chi sbaglia nome, email e cf deve vederseli dire tutti e tre
 * insieme, non uno per salvataggio.
 *
 * I Pattern sono compilati una volta dalle regex centralizzate in
 * {@link RegexCostanti}.
 */
public class UtenteValidation {
	private static final Logger log = LogManager.getLogger(UtenteValidation.class);

	private static final Pattern EMAIL = Pattern.compile(RegexCostanti.EMAIL);
	private static final Pattern CF = Pattern.compile(RegexCostanti.CF);
	private static final Pattern NOME = Pattern.compile(RegexCostanti.NOME);

	// lunghezza massima di nome e cognome: rispecchia la colonna VARCHAR2(100) sul DB.
	// Controllata a parte dalla regex per dare un errore distinto ("troppo lungo") invece
	// di far arrivare la stringa all'INSERT e prendere un ORA-12899 -> 500 anziche' 400.
	private static final int LUNGHEZZA_MAX_NOME = 100;

	// eta' minima per registrarsi: 18 anni. La data di nascita e' create-only (editabile=no),
	// quindi la sua validazione sta in validaUtente, non nella condivisa validaAnagrafica.
	private static final int ETA_MINIMA = 18;

	private UtenteValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * LOGIN - PRESENZA (forma): email e password devono essere entrambe
	 * valorizzate. Come validaUtente e' un controllo di FORMA, senza accesso al DB.
	 *
	 * ATTENZIONE: NON lancia una {@link ValidazioneException} (400) come le
	 * validazioni delle anagrafiche, ma CREDENZIALI_NON_VALIDE (401). Sul login il
	 * 400 sarebbe un'informazione di troppo: distinguere "richiesta malformata" da
	 * "credenziali errate" dice a chi prova email a caso se ha almeno indovinato la
	 * forma. 401 uniforme, come in {@link #validaCongruenza}.
	 */
	public static void validaCredenziali(String email, String password, List<String> errori)
			throws ValidazioneException {
		if (null == email) {
			errori.add("credenziali: email non valorizzata");
		}
		if (null == password) {
			errori.add("credenziali: password non valorizzata");
		}
		if (!errori.isEmpty()) {
			throw new ValidazioneException(TipoErrore.CREDENZIALI_NON_VALIDE, errori);
		}
	}

	/**
	 * LOGIN - CONGRUENZA (merito): l'utente cercato per email deve esistere, la
	 * password deve combaciare e l'utente deve essere ATTIVO. Separata da
	 * validaCredenziali come validaSostanziale lo e' da validaUtente: valuta il
	 * dato letto dal DB (l'utente, gia' recuperato dal controller). 401 UNIFORME:
	 * utente assente, password errata e utente disattivato NON si distinguono, per
	 * non rivelare quali email sono registrate ne' quali account sono stati chiusi.
	 *
	 * Il disattivato si ferma QUI, e non nel controller, perche' e' una condizione
	 * di merito sull'utente letto: la stessa natura della password che non
	 * combacia.
	 */
	public static void validaCongruenza(String password, Utente utenteTrovato, List<String> errori)
			throws ValidazioneException {
		if (null == utenteTrovato || !password.equals(utenteTrovato.getPassword())) {
			log.debug("[UtenteValidation] validaCongruenza - credenziali non valide");
			errori.add("Credenziali non valide");
		} else if (isDisattivato(utenteTrovato)) {
			log.debug("[UtenteValidation] validaCongruenza - utente disattivato: respinto");
			errori.add("Credenziali non valide");
		}
		if (!errori.isEmpty()) {
			throw new ValidazioneException(TipoErrore.CREDENZIALI_NON_VALIDE, errori);
		}
	}

	/**
	 * true se l'utente e' DISATTIVATO (stato 2). Predicato condiviso, ed e' il motivo
	 * per cui sta qui e non dentro validaCongruenza: la stessa regola serve a tre
	 * flussi con esiti diversi - login negato (401, {@link #validaCongruenza}),
	 * operazione negata a chi era gia' dentro (403,
	 * {@code AutorizzazioneValidator.identifica}) e apertura di un conto respinta
	 * (400, {@code ContoValidation.validaSostanziale}). Tre esiti, una sola riga di
	 * regola.
	 *
	 * Lo stato e' NOT NULL sul DB, ma il null si tratta come "attivo": una riga senza
	 * stato leggibile non deve chiudere fuori un utente per un difetto di mappatura.
	 */
	public static boolean isDisattivato(Utente utente) {
		if (null != utente && null != utente.getStato()
				&& StatoCostanti.DISATTIVATO.equals(utente.getStato().getId())) {
			return true;
		} else {
			return false;
		}
	}

	/**
	 * CREATE: campi comuni + password (obbligatoria alla creazione).
	 *
	 * Accumula TUTTI gli errori e lancia una sola volta in fondo: il chiamante
	 * riceve l'elenco completo dei campi da correggere, non il primo.
	 */
	public static void validaUtente(UtenteRequestDTO richiestaUtenteDTO, List<String> errori)
			throws ValidazioneException {
		if (null == richiestaUtenteDTO) {
			log.debug("[UtenteValidation] validaUtente - richiesta null: respinta");
			errori.add("Richiesta utente non valorizzata");
		} else {
			validaAnagrafica(richiestaUtenteDTO, errori);
			// password: obbligatoria SOLO qui, in creazione (in update non si tocca)
			if (null == richiestaUtenteDTO.getPassword() || richiestaUtenteDTO.getPassword().trim().isEmpty()) {
				errori.add("utente: password non valorizzata");
			}
			// data di nascita: OBBLIGATORIA in creazione, create-only come la password. Il
			// FORMATO lo garantisce il tipo LocalDate (un JSON malformato lo respinge gia' la
			// deserializzazione, prima di arrivare qui). Se presente: nel passato e con eta'
			// >= ETA_MINIMA.
			if (null == richiestaUtenteDTO.getDataNascita()) {
				errori.add("utente: data di nascita non valorizzata");
			} else {
				LocalDate dataNascita = richiestaUtenteDTO.getDataNascita();
				LocalDate oggi = LocalDate.now();
				if (dataNascita.isAfter(oggi)) {
					errori.add("utente: data di nascita non puo' essere nel futuro");
				} else if (Period.between(dataNascita, oggi).getYears() < ETA_MINIMA) {
					errori.add("utente: l'utente deve avere almeno " + ETA_MINIMA + " anni");
				}
			}
		}
		if (!errori.isEmpty()) {
			log.debug("[UtenteValidation] validaUtente - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/**
	 * UPDATE: id obbligatorio + campi comuni, SENZA password (non si aggiorna in
	 * update).
	 */
	public static void validaUtenteUpdate(UtenteRequestDTO richiestaUtenteDTO, List<String> errori)
			throws ValidazioneException {
		if (null == richiestaUtenteDTO) {
			log.debug("[UtenteValidation] validaUtenteUpdate - richiesta null: respinta");
			errori.add("Richiesta utente non valorizzata");
		} else {
			// id: obbligatorio SOLO qui, in aggiornamento (in create lo genera il DB)
			if (null == richiestaUtenteDTO.getId()) {
				errori.add("utente: id non valorizzato");
			}
			validaAnagrafica(richiestaUtenteDTO, errori);
			// niente password: in update non si aggiorna
		}
		if (!errori.isEmpty()) {
			log.debug("[UtenteValidation] validaUtenteUpdate - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/**
	 * Anagrafica comune a CREATE e UPDATE: nome, cognome, email (presenza +
	 * formato), cf (presenza + formato). ACCUMULA nella lista ricevuta, NON lancia:
	 * il throw appartiene ai due punti d'ingresso pubblici, che aggiungono ciascuno
	 * i propri controlli specifici (la password in create, l'id in update) prima di
	 * lanciare una volta sola. Chiamata con richiesta gia' verificata non nulla dai
	 * due chiamanti.
	 */
	private static void validaAnagrafica(UtenteRequestDTO richiestaUtenteDTO, List<String> errori) {
		// VUOTO = ASSENTE su tutti i campi testuali: una form web manda "" per un
		// campo non compilato, non null, quindi il solo controllo su null lo
		// lascerebbe passare. Nome e cognome finirebbero all'INSERT, dove Oracle
		// converte la stringa vuota in NULL e la colonna NOT NULL risponde ORA-01400:
		// un 409 di violazione vincolo al posto di un 400 che dice quale campo manca.
		// nome: presenza, poi formato, poi lunghezza
		if (null == richiestaUtenteDTO.getNome() || richiestaUtenteDTO.getNome().trim().isEmpty()) {
			errori.add("utente: nome non valorizzato");
		} else if (!NOME.matcher(richiestaUtenteDTO.getNome()).matches()) {
			errori.add("utente: nome in formato non valido (solo lettere, spazi, apostrofi e trattini)");
		} else if (richiestaUtenteDTO.getNome().length() > LUNGHEZZA_MAX_NOME) {
			errori.add("utente: nome troppo lungo (massimo " + LUNGHEZZA_MAX_NOME + " caratteri)");
		}
		// cognome: presenza, poi formato, poi lunghezza
		if (null == richiestaUtenteDTO.getCognome() || richiestaUtenteDTO.getCognome().trim().isEmpty()) {
			errori.add("utente: cognome non valorizzato");
		} else if (!NOME.matcher(richiestaUtenteDTO.getCognome()).matches()) {
			errori.add("utente: cognome in formato non valido (solo lettere, spazi, apostrofi e trattini)");
		} else if (richiestaUtenteDTO.getCognome().length() > LUNGHEZZA_MAX_NOME) {
			errori.add("utente: cognome troppo lungo (massimo " + LUNGHEZZA_MAX_NOME + " caratteri)");
		}
		// email: prima presenza, poi formato
		if (null == richiestaUtenteDTO.getEmail() || richiestaUtenteDTO.getEmail().trim().isEmpty()) {
			errori.add("utente: email non valorizzata");
		} else if (!EMAIL.matcher(richiestaUtenteDTO.getEmail()).matches()) {
			errori.add("utente: email in formato non valido");
		}
		// cf: prima presenza, poi formato
		if (null == richiestaUtenteDTO.getCf() || richiestaUtenteDTO.getCf().trim().isEmpty()) {
			errori.add("utente: cf non valorizzato");
		} else if (!CF.matcher(richiestaUtenteDTO.getCf()).matches()) {
			errori.add("utente: codice fiscale in formato non valido (16 caratteri, es. RSSMRA80A01H501U)");
		}
	}

	/**
	 * Validazione sostanziale (DB): esistenza del ruolo referenziato e UNICITA' di
	 * email e cf (le due colonne UNIQUE su UTENTE). Il duplicato lo becchiamo QUI, con
	 * un messaggio parlante ("email gia' registrata"), invece di lasciarlo esplodere
	 * sul vincolo all'INSERT - dove il repository lo appiattirebbe in un generico
	 * "violazione di vincolo" senza dire QUALE campo. Il catch del repository resta
	 * comunque come rete per la race (due insert simultanei della stessa email).
	 *
	 * Dichiara {@code BusinessException} e non {@code ValidazioneException} perche'
	 * ne puo' uscire anche un errore TECNICO del repository (DB irraggiungibile,
	 * mapper rotto), che deve restare un 500: solo assenza del ruolo e duplicati -
	 * accumulati qui sotto - diventano un 400.
	 */
	public static void validaSostanziale(UtenteRequestDTO richiestaUtenteDTO, SqlSession sqlSession,
			List<String> errori) throws BusinessException {
		if (null == richiestaUtenteDTO.getRuoloId()) {
			errori.add("ruolo: id non valorizzato");
		} else {
			try {
				// esistenza a DB: findById lancia EntitaNonTrovataException se l'id non esiste
				new RuoloRepository().findById(sqlSession, richiestaUtenteDTO.getRuoloId());
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("ruolo inesistente con id " + richiestaUtenteDTO.getRuoloId());
			}
		}
		// email UNIQUE: non deve essere gia' di un ALTRO utente. findByEmail ritorna null
		// se libera; se trova qualcuno con id DIVERSO dal proprio e' un duplicato. In
		// create l'id del DTO e' null, quindi qualsiasi match e' duplicato; in update
		// l'utente trova SE STESSO sulla propria email, e quello NON e' un errore.
		if (null != richiestaUtenteDTO.getEmail()) {
			Utente conStessaEmail = new UtenteRepository().findByEmail(sqlSession, richiestaUtenteDTO.getEmail());
			if (null != conStessaEmail && !conStessaEmail.getId().equals(richiestaUtenteDTO.getId())) {
				errori.add("email gia' registrata: " + richiestaUtenteDTO.getEmail());
			}
		}
		// cf UNIQUE: stessa logica dell'email
		if (null != richiestaUtenteDTO.getCf()) {
			Utente conStessoCf = new UtenteRepository().findByCf(sqlSession, richiestaUtenteDTO.getCf());
			if (null != conStessoCf && !conStessoCf.getId().equals(richiestaUtenteDTO.getId())) {
				errori.add("codice fiscale gia' registrato: " + richiestaUtenteDTO.getCf());
			}
		}
		if (!errori.isEmpty()) {
			log.debug("[UtenteValidation] validaSostanziale - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}
}
