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
 * Tutte RICEVONO dal chiamante la lista degli errori gia' inizializzata e vi
 * ACCUMULANO dentro. Poi si dividono in due stili:
 * <ul>
 * <li>le ANAGRAFICHE ({@link #validaUtente}, {@link #validaUtenteUpdate},
 * {@link #validaSostanziale}) ACCUMULANO e RITORNANO la lista, lanciando
 * {@link ValidazioneException} SOLO nel catch (errore tecnico). E' il
 * CONTROLLER a fare {@code isEmpty()} e a trasformare la lista piena in
 * VALIDAZIONE -> 400, come gia' fa con {@code AutorizzazioneValidator};</li>
 * <li>le due del LOGIN ({@link #validaCredenziali}, {@link #validaCongruenza})
 * invece in fondo LANCIANO da sole CREDENZIALI_NON_VALIDE -> 401, con messaggio
 * uniforme, per non rivelare quali email siano registrate.</li>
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
	private static final Pattern TELEFONO = Pattern.compile(RegexCostanti.TELEFONO_CONTATTO);
	private static final Pattern CODICE_ACCOUNT = Pattern.compile(RegexCostanti.CODICE_ACCOUNT);

	// lunghezza massima di nome e cognome: rispecchia la colonna VARCHAR2(100) sul
	// DB.
	// Controllata a parte dalla regex per dare un errore distinto ("troppo lungo")
	// invece
	// di far arrivare la stringa all'INSERT e prendere un ORA-12899 -> 500 anziche'
	// 400.
	private static final int LUNGHEZZA_MAX_NOME = 100;

	// lunghezze massime dell'anagrafica di contatto: rispecchiano le colonne a DB
	// (NUMERO_TELEFONO VARCHAR2(20), INDIRIZZO_RESIDENZA VARCHAR2(200),
	// PROFESSIONE VARCHAR2(100)). Come per il nome, il controllo qui da' un 400
	// "troppo lungo" invece di lasciar esplodere un ORA-12899 (500) all'INSERT.
	private static final int LUNGHEZZA_MAX_TELEFONO = 20;
	private static final int LUNGHEZZA_MAX_INDIRIZZO = 200;
	private static final int LUNGHEZZA_MAX_PROFESSIONE = 100;

	// eta' minima per registrarsi: 18 anni. La data di nascita e' create-only
	// (editabile=no),
	// quindi la sua validazione sta in validaUtente, non nella condivisa
	// validaAnagrafica.
	private static final int ETA_MINIMA = 18;

	private UtenteValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * UNICO validatore sintattico dell'identita' del chiamante (codice + email), riusato
	 * da TUTTE le filiere che ricevono sempre la coppia: pagamenti (via
	 * {@code validaComune}), letture ({@code get*}), CRUD (crea/aggiorna/disattiva).
	 * Codice: presenza + FORMATO; email: presenza - le due meta' che
	 * {@code identificaChiamante} vuole congruenti. ACCUMULA e RITORNA la lista: decide
	 * il controller col {@code size()}. Catch unico per il solo errore TECNICO.
	 */
	public static List<String> validaSintatticaIdentitaChiamante(String codiceAccount, String emailChiamante,
			List<String> errori) throws ValidazioneException {
		try {
			if (null == codiceAccount || !CODICE_ACCOUNT.matcher(codiceAccount.trim()).matches()) {
				errori.add("identifica: codice account non valido");
			}
			if (null == emailChiamante || emailChiamante.trim().isEmpty()) {
				errori.add("identifica: email non valorizzata");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaSintatticaIdentitaChiamante");
		}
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
	 * true se l'utente e' DISATTIVATO (stato 2). Predicato condiviso, ed e' il
	 * motivo per cui sta qui e non dentro validaCongruenza: la stessa regola serve
	 * a tre flussi con esiti diversi - login negato (401,
	 * {@link #validaCongruenza}), operazione negata a chi era gia' dentro (403,
	 * {@code AutorizzazioneValidator.identifica}) e apertura di un conto respinta
	 * (400, {@code ContoValidation.validaSostanziale}). Tre esiti, una sola riga di
	 * regola.
	 *
	 * Lo stato e' NOT NULL sul DB, ma il null si tratta come "attivo": una riga
	 * senza stato leggibile non deve chiudere fuori un utente per un difetto di
	 * mappatura.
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
	 * ACCUMULA gli errori e RITORNA la lista; lancia {@link ValidazioneException}
	 * SOLO nel catch, per l'errore tecnico imprevisto. Il controllo su
	 * {@code isEmpty()} e lo status (VALIDAZIONE -> 400) li fa il controller.
	 */
	public static List<String> validaUtente(UtenteRequestDTO richiestaUtenteDTO, List<String> errori)
			throws ValidazioneException {
		try {
			if (null == richiestaUtenteDTO) {
				log.debug("[UtenteValidation] validaUtente - richiesta null: respinta");
				errori.add("Richiesta utente non valorizzata");
				return errori;
			}
			validaAnagrafica(richiestaUtenteDTO, errori);
			// password: obbligatoria SOLO qui, in creazione (in update non si tocca)
			if (null == richiestaUtenteDTO.getPassword() || richiestaUtenteDTO.getPassword().trim().isEmpty()) {
				errori.add("utente: password non valorizzata");
			}
			// data di nascita: OBBLIGATORIA in creazione, create-only come la password. Il
			// FORMATO lo garantisce il tipo LocalDate (un JSON malformato lo respinge gia'
			// la
			// deserializzazione, prima di arrivare qui). Se presente: nel passato e con
			// eta'
			// >= ETA_MINIMA.
			else if (null == richiestaUtenteDTO.getDataNascita()) {
				errori.add("utente: data di nascita non valorizzata");
			} else {
				LocalDate dataNascita = richiestaUtenteDTO.getDataNascita();
				LocalDate oggi = LocalDate.now();
				if (dataNascita.isAfter(oggi)) {
					errori.add("utente: la data di nascita non puo' essere nel futuro");
				} else if (Period.between(dataNascita, oggi).getYears() < ETA_MINIMA) {
					errori.add("utente: l'utente deve avere almeno " + ETA_MINIMA + " anni");
				}
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico in validaUtente", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * UPDATE: id obbligatorio + campi comuni, SENZA password (non si aggiorna in
	 * update).
	 *
	 * Come {@link #validaUtente}: ACCUMULA e RITORNA la lista, lancia solo nel
	 * catch (tecnico). Il controllo su {@code isEmpty()} lo fa il controller.
	 */
	public static List<String> validaUtenteUpdate(UtenteRequestDTO richiestaUtenteDTO, List<String> errori)
			throws ValidazioneException {
		try {
			if (null == richiestaUtenteDTO) {
				log.debug("[UtenteValidation] validaUtenteUpdate - richiesta null: respinta");
				errori.add("Richiesta utente non valorizzata");
				return errori;
			}
			// id: obbligatorio SOLO qui, in aggiornamento (in create lo genera il DB)
			if (null == richiestaUtenteDTO.getId()) {
				errori.add("utente: id non valorizzato");
			}
			validaAnagrafica(richiestaUtenteDTO, errori);
			// niente password: in update non si aggiorna
		} catch (Exception eccezione) {
			log.error("errore tecnico in validaUtenteUpdate", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * Anagrafica comune a CREATE e UPDATE: nome, cognome, email (presenza +
	 * formato), cf (presenza + formato). ACCUMULA nella lista ricevuta, NON lancia:
	 * il throw appartiene ai due punti d'ingresso pubblici, che aggiungono ciascuno
	 * i propri controlli specifici (la password in create, l'id in update) prima di
	 * lanciare una volta sola. Chiamata con richiesta gia' verificata non nulla dai
	 * due chiamanti.
	 */
	private static void validaAnagrafica(UtenteRequestDTO richiestaUtenteDTO, List<String> errori)
			throws ValidazioneException {
		try {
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
			// numero di telefono: presenza, poi formato, poi lunghezza (colonna NOT NULL VARCHAR2(20))
			if (null == richiestaUtenteDTO.getNumeroTelefono()
					|| richiestaUtenteDTO.getNumeroTelefono().trim().isEmpty()) {
				errori.add("utente: numero di telefono non valorizzato");
			} else if (!TELEFONO.matcher(richiestaUtenteDTO.getNumeroTelefono()).matches()) {
				errori.add("utente: numero di telefono in formato non valido");
			} else if (richiestaUtenteDTO.getNumeroTelefono().length() > LUNGHEZZA_MAX_TELEFONO) {
				errori.add(
						"utente: numero di telefono troppo lungo (massimo " + LUNGHEZZA_MAX_TELEFONO + " caratteri)");
			}
			// indirizzo di residenza: presenza, poi lunghezza (colonna NOT NULL
			// VARCHAR2(200))
			if (null == richiestaUtenteDTO.getIndirizzoResidenza()
					|| richiestaUtenteDTO.getIndirizzoResidenza().trim().isEmpty()) {
				errori.add("utente: indirizzo di residenza non valorizzato");
			} else if (richiestaUtenteDTO.getIndirizzoResidenza().length() > LUNGHEZZA_MAX_INDIRIZZO) {
				errori.add("utente: indirizzo di residenza troppo lungo (massimo " + LUNGHEZZA_MAX_INDIRIZZO
						+ " caratteri)");
			}
			// professione: presenza, poi lunghezza (colonna NOT NULL VARCHAR2(100))
			if (null == richiestaUtenteDTO.getProfessione() || richiestaUtenteDTO.getProfessione().trim().isEmpty()) {
				errori.add("utente: professione non valorizzata");
			} else if (richiestaUtenteDTO.getProfessione().length() > LUNGHEZZA_MAX_PROFESSIONE) {
				errori.add("utente: professione troppo lunga (massimo " + LUNGHEZZA_MAX_PROFESSIONE + " caratteri)");
			}
			// ruolo: PRESENZA dell'id (forma). L'ESISTENZA a DB la verifica validaSostanziale.
			// Obbligatorio sia in create sia in update: un ruolo.id null farebbe scattare il
			// vincolo FK NOT NULL (409) invece di questo 400 parlante.
			if (null == richiestaUtenteDTO.getRuoloId()) {
				errori.add("ruolo: id non valorizzato");
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico in valida anagrafica", eccezione);
			throw new ValidazioneException("errore tecnico in corso di validazione anagrafica", eccezione);
		}
	}

	/**
	 * Validazione sostanziale (DB): esistenza del ruolo referenziato e UNICITA' di
	 * email e cf (le due colonne UNIQUE su UTENTE). Il duplicato lo becchiamo QUI,
	 * con un messaggio parlante ("email gia' registrata"), invece di lasciarlo
	 * esplodere sul vincolo all'INSERT - dove il repository lo appiattirebbe in un
	 * generico "violazione di vincolo" senza dire QUALE campo. Il catch del
	 * repository resta comunque come rete per la race (due insert simultanei della
	 * stessa email).
	 *
	 * Un UNICO try/catch avvolge gli accessi al DB, come
	 * {@code AutorizzazioneValidator.verificaChiamanteAttivo}: il {@code catch}
	 * serve SOLO all'errore TECNICO imprevisto - DB irraggiungibile, mapper rotto,
	 * o il findById del ruolo su un id inesistente - che viene loggato e rilanciato
	 * come {@link ValidazioneException}.
	 *
	 * NON decide nulla sulla lista: ACCUMULA gli errori di merito (email/cf
	 * duplicati) e la RITORNA. Il controllo su {@code isEmpty()} e l'attribuzione
	 * dello status (VALIDAZIONE -> 400) li fa il CONTROLLER, unico strato che
	 * assegna un esito.
	 */
	public static List<String> validaSostanziale(UtenteRequestDTO richiestaUtenteDTO, SqlSession sqlSession,
			List<String> errori) throws ValidazioneException {
		try {
			// esistenza del ruolo a DB (la PRESENZA dell'id la controlla validaAnagrafica).
			// Guard sul null: se l'id manca - gia' segnalato come strutturale - si salta il
			// DB, senza aggiungere un doppione. findById lancia EntitaNonTrovataException se
			// l'id non esiste: niente mini-catch, la raccoglie il catch unico in fondo.
			if (null != richiestaUtenteDTO.getRuoloId()) {
				new RuoloRepository().findById(sqlSession, richiestaUtenteDTO.getRuoloId());
			}
			// email UNIQUE: non deve essere gia' di un ALTRO utente. findByEmail ritorna
			// null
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
		} catch (Exception eccezione) {
			log.error("errore tecnico in validaSostanziale", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		// niente isEmpty() qui: la lista la valuta il controller
		return errori;
	}
}
