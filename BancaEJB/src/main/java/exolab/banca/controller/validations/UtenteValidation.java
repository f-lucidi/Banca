package exolab.banca.controller.validations;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.RuoloRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.CredenzialiNonValideException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Validazione della richiesta di Utente. Schema di Libreria:
 * <ul>
 *   <li>{@link #validaUtente} - CREATE: campi comuni + password;</li>
 *   <li>{@link #validaUtenteUpdate} - UPDATE: id obbligatorio + campi comuni,
 *       SENZA password (in update la password non si tocca);</li>
 *   <li>{@link #validaSostanziale} - esistenza a DB del ruolo.</li>
 * </ul>
 * Tutte ACCUMULANO gli errori e ritornano {@code null} (valido) o la lista.
 * I Pattern sono compilati una volta dalle regex centralizzate in {@link RegexCostanti}.
 */
public class UtenteValidation {
	private static final Logger log = LogManager.getLogger(UtenteValidation.class);

	private static final Pattern EMAIL = Pattern.compile(RegexCostanti.EMAIL);
	private static final Pattern CF = Pattern.compile(RegexCostanti.CF);

	private UtenteValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * LOGIN - PRESENZA (forma): email e password devono essere entrambe valorizzate.
	 * Come validaUtente e' un controllo di FORMA, senza accesso al DB. A differenza
	 * delle validazioni che accumulano errori (-> ValidazioneException 400), qui il
	 * fallimento e' un 401: CredenzialiNonValideException.
	 */
	public static void validaCredenziali(String email, String password) throws CredenzialiNonValideException {
		if (null == email || null == password) {
			log.debug("[UtenteValidation] validaCredenziali - email o password non valorizzate: respinta");
			throw new CredenzialiNonValideException("Email e password sono obbligatorie");
		}
	}

	/**
	 * LOGIN - CONGRUENZA (merito): l'utente cercato per email deve esistere e la
	 * password deve combaciare. Separata da validaCredenziali come validaSostanziale
	 * lo e' da validaUtente: valuta il dato letto dal DB (l'utente, gia' recuperato
	 * dal controller). 401 UNIFORME: utente assente e password errata NON si
	 * distinguono, per non rivelare quali email sono registrate.
	 */
	public static void validaCongruenza(String password, Utente utenteTrovato) throws CredenzialiNonValideException {
		if (null == utenteTrovato || !password.equals(utenteTrovato.getPassword())) {
			log.debug("[UtenteValidation] validaCongruenza - credenziali non valide");
			throw new CredenzialiNonValideException("Credenziali non valide");
		}
	}

	/** CREATE: campi comuni + password (obbligatoria alla creazione). */
	public static List<String> validaUtente(UtenteRequestDTO richiestaUtenteDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaUtenteDTO) {
			log.debug("[UtenteValidation] validaUtente - richiesta null: respinta");
			errori.add("Richiesta utente non valorizzata");
			return errori;
		}
		validaCampiComuni(richiestaUtenteDTO, errori);
		if (null == richiestaUtenteDTO.getPassword()) {
			errori.add("utente: password non valorizzata");
		}
		return errori.isEmpty() ? null : errori;
	}

	/** UPDATE: id obbligatorio + campi comuni, SENZA password (non si aggiorna in update). */
	public static List<String> validaUtenteUpdate(UtenteRequestDTO richiestaUtenteDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaUtenteDTO) {
			log.debug("[UtenteValidation] validaUtenteUpdate - richiesta null: respinta");
			errori.add("Richiesta utente non valorizzata");
			return errori;
		}
		if (null == richiestaUtenteDTO.getId()) {
			errori.add("utente: id non valorizzato");
		}
		validaCampiComuni(richiestaUtenteDTO, errori);
		return errori.isEmpty() ? null : errori;
	}

	/** Campi comuni a create e update: nome, cognome, email (formato), cf (formato). */
	private static void validaCampiComuni(UtenteRequestDTO richiestaUtenteDTO, List<String> errori) {
		if (null == richiestaUtenteDTO.getNome()) {
			errori.add("utente: nome non valorizzato");
		}
		if (null == richiestaUtenteDTO.getCognome()) {
			errori.add("utente: cognome non valorizzato");
		}
		// email: prima presenza, poi formato
		if (null == richiestaUtenteDTO.getEmail()) {
			errori.add("utente: email non valorizzata");
		} else if (!EMAIL.matcher(richiestaUtenteDTO.getEmail()).matches()) {
			errori.add("utente: email in formato non valido");
		}
		// cf: prima presenza, poi formato
		if (null == richiestaUtenteDTO.getCf()) {
			errori.add("utente: cf non valorizzato");
		} else if (!CF.matcher(richiestaUtenteDTO.getCf()).matches()) {
			errori.add("utente: codice fiscale in formato non valido (16 caratteri, es. RSSMRA80A01H501U)");
		}
	}

	/** Validazione sostanziale (DB): esistenza del ruolo referenziato. */
	public static List<String> validaSostanziale(UtenteRequestDTO richiestaUtenteDTO, SqlSession sqlSession)
			throws BusinessException {
		List<String> errori = new ArrayList<>();
		errori.addAll(validaRuolo(richiestaUtenteDTO, sqlSession));
		return errori.isEmpty() ? null : errori;
	}

	private static List<String> validaRuolo(UtenteRequestDTO richiestaUtenteDTO, SqlSession sqlSession)
			throws BusinessException {
		List<String> errori = new ArrayList<>();
		if (null == richiestaUtenteDTO.getRuoloId()) {
			errori.add("ruolo: id non valorizzato");
			return errori;
		}
		try {
			// esistenza a DB: findById lancia EntitaNonTrovataException se l'id non esiste
			new RuoloRepository().findById(sqlSession, richiestaUtenteDTO.getRuoloId());
		} catch (EntitaNonTrovataException eccezione) {
			errori.add("ruolo inesistente con id " + richiestaUtenteDTO.getRuoloId());
		}
		return errori;
	}
}
