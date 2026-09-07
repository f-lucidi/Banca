package exolab.banca.controller.policy;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.model.Chiamante;
import exolab.banca.utility.constants.RuoloCostanti;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * AUTORIZZAZIONE come POLICY PURA: regole di permesso che operano su un
 * {@link Chiamante} GIA' RISOLTO (identita', ruolo e stato letti a monte), MAI sul
 * DB. L'identita' la risolve CHI CHIAMA con il cross-check codice+email
 * ({@code UtenteController.identificaChiamante}) e passa qui il Chiamante gia' pronto.
 * Queste regole prendono il posto delle vecchie
 * annotazioni @SoloAdmin/@Autenticato e del filtro che le leggeva: niente di
 * implicito, e' il controller che chiede.
 *
 * <ul>
 * <li>{@link #verificaChiamanteAttivo} - AUTENTICAZIONE: chiamante presente, attivo e
 *     con ruolo leggibile (403 uniforme e opaco);</li>
 * <li>{@link #verificaTitolareOOperatore} - PROPRIETA': opera sulla risorsa solo il
 *     titolare o un operatore (403);</li>
 * <li>{@link #verificaOperatore} - RUOLO: operazione riservata all'operatore (403);</li>
 * <li>{@link #isOperatore} - DECISIONE (booleano, non respinta): scegliere quale
 *     meta' dei dati comporre.</li>
 * </ul>
 *
 * Le verifiche NON tornano a DB: sono letture pure sul chiamante gia' risolto (ruolo,
 * id). Il controller lo risolve UNA volta e poi verifica quante volte serve, senza una
 * seconda query per la stessa riga.
 *
 * Il ruolo su cui si decide deve venire dal DATABASE (chi risolve il Chiamante lo
 * rilegge sempre da li', mai dal body): altrimenti basterebbe scrivere ADMIN nel
 * payload per diventarlo. Un chiamante risolto vale gia' come "autenticato": identita'
 * sconosciuta -> Chiamante null -> 403.
 *
 * Utility class: solo metodi statici. Le tre verifiche che NEGANO ACCUMULANO gli
 * errori nella lista e la RITORNANO, come l'intera famiglia delle *Validation: e' il
 * controller a fare {@code size()} e a lanciare la {@link BusinessException} con
 * {@link TipoErrore#ACCESSO_NEGATO} (403). L'autorizzazione e' una validazione anche
 * lei, cambia solo la natura dell'errore: non "i dati che hai mandato sono sbagliati"
 * (400) ma "i dati vanno bene, sei tu che non puoi" (403). L'unico throw INTERNO e'
 * quello del catch TECNICO ({@link ValidazioneException}, 500 imprevisto).
 *
 * Resta booleano solo cio' che DECIDE e non NEGA: {@link #isOperatore}, usato per
 * scegliere quale meta' dei dati comporre, e {@code ContoValidation.isVisibileAlCliente},
 * che filtra una lista. La differenza e' netta: chi nega accumula (e il controller
 * lancia), chi sceglie ritorna un booleano.
 */
public class AutorizzazioneValidator {
	private static final Logger log = LogManager.getLogger(AutorizzazioneValidator.class);

	private AutorizzazioneValidator() {
		// utility class: solo metodi statici
	}

	/**
	 * AUTENTICAZIONE (403): verifica che il {@link Chiamante} GIA' RISOLTO a monte sia
	 * presente, ATTIVO e con ruolo LEGGIBILE. Non tocca il DB e non risolve l'identita'
	 * - quella l'ha gia' fatta chi chiama; qui si legge solo lo stato del Chiamante.
	 * ACCUMULA l'errore nella lista e la RITORNA: e' il controller a fare {@code size()}
	 * e a lanciare ACCESSO_NEGATO (403). L'unico throw INTERNO e' il catch TECNICO
	 * ({@link ValidazioneException}, 500 imprevisto).
	 *
	 * 403 UNIFORME e OPACO, come il 401 di {@link UtenteValidation#validaCongruenza}:
	 * chiamante null (identita' sconosciuta a monte), utente DISATTIVATO e ruolo non
	 * leggibile danno lo STESSO messaggio. L'identita' la dichiara il client senza
	 * password: un messaggio "utente disattivato" direbbe a chiunque provi identita' a
	 * caso che quell'account esiste ed e' stato chiuso, cioe' proprio cio' che il login
	 * tace. La distinzione resta nel LOG, sul server, e non torna al chiamante.
	 *
	 * Qui si nega anche al DISATTIVATO, e non solo al login: il client tiene l'identita'
	 * in sessione, quindi chi era gia' dentro continuerebbe a operare fino al prossimo
	 * accesso. Passando di qui OGNI operazione autenticata, la disattivazione ha effetto
	 * immediato senza doverla ricordare in ogni controller.
	 *
	 * @return la lista errori (vuota se il chiamante e' valido; il controller decide il 403)
	 * @throws ValidazioneException solo per un guasto TECNICO imprevisto (500)
	 */
	public static List<String> verificaChiamanteAttivo(Chiamante chiamante, List<String> errori) throws ValidazioneException {
		try {
			log.debug("identifico il chiamante: {}", chiamante);
			// 403 UNIFORME: email assente, sconosciuta, utente disattivato o ruolo non
			// leggibile danno lo STESSO messaggio - emailChiamante la dichiara il client
			// senza password, un messaggio specifico rivelerebbe l'esistenza dell'account.
			// La distinzione resta nel log, sul server. NIENTE try/catch: le respinte
			// lanciano ACCESSO_NEGATO (403); il guasto tecnico del lookup propaga come
			// 500 - non lo incarto perche' avrebbe lo stesso tipo Java delle respinte e le
			// trasformerebbe anch'esse in 500.
			if (null == chiamante) {
				log.debug("accesso negato a: chiamante non valorizzato");
				errori.add("identifica: utente non valorizzato");
				return errori;
			}
			// stato disattivato (id STATO = 2): stessa lettura che faceva
			// UtenteValidation.isDisattivato sull'Utente, ora sul campo gia' proiettato.
			else if (StatoCostanti.DISATTIVATO.equals(chiamante.getIdStato())) {
				log.debug("accesso negato a {}: chiamante disattivato", chiamante);
				errori.add("identifica: utente non trovato");
				return errori;
			}
			// il RUOLO deve essere LEGGIBILE: e' cio' da cui si ricava operatore. Se il
			// join non l'ha agganciato (ruoloDescrizione null) operatore sarebbe un
			// indovinello: meglio negare 403 qui, in un punto solo, che consegnare un
			// Chiamante ambiguo su cui ogni verifica a valle si fiderebbe di un flag a
			// caso.
			else if (null == chiamante.getRuoloDescrizione()) {
				log.debug("accesso negato a {}: ruolo non leggibile", chiamante);
				errori.add("identifica: ruolo non leggibile");
				return errori;
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico durante l'identificazione del chiamante", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * VERIFICA: il chiamante puo' operare su una risorsa il cui proprietario e'
	 * idProprietario? L'operatore sempre, il cliente solo su se stesso. Se non puo',
	 * ACCUMULA l'errore e RITORNA la lista: il 403 lo lancia il controller col
	 * {@code size()}.
	 *
	 * idProprietario va ricavato dalla risorsa GIA' RILETTA da DB (es.
	 * {@code contoMittente.getUtente().getId()}), mai da un id che arriva dal
	 * client: altrimenti basterebbe dichiararsi proprietari di se' per passare.
	 */
	public static List<String> verificaTitolareOOperatore(Chiamante chiamante, Integer idProprietario,
			List<String> errori) throws ValidazioneException {
		try {
			boolean consentito = RuoloCostanti.ADMIN.equalsIgnoreCase(chiamante.getRuoloDescrizione())
					|| (null != idProprietario && idProprietario.equals(chiamante.getId()));
			if (!consentito) {
				log.debug("accesso negato al chiamante {}: non puo' operare sulla risorsa di {}", chiamante.getId(),
						idProprietario);
				errori.add("autorizzaChiamante: chiamante non autorizzato");
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico durante la verifica di autorizzazione sul ruolo", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * DECISIONE (non respinta): il chiamante e' un operatore? Lettura pura del
	 * ruolo, null-safe, che i punti di VISTA usano per scegliere quale meta' dei
	 * dati comporre (dashboard, filtro conti/movimenti). Chi NEGA usa
	 * {@link #verificaOperatore}; chi SCEGLIE usa questo.
	 */
	public static boolean isOperatore(Chiamante chiamante) {
		return null != chiamante && null != chiamante.getRuoloDescrizione()
				&& RuoloCostanti.ADMIN.equalsIgnoreCase(chiamante.getRuoloDescrizione().trim());
	}

	/**
	 * VERIFICA (respinta): l'operazione e' riservata all'operatore. Prima passa da
	 * {@link #verificaChiamanteAttivo} (utente valido, attivo, ruolo leggibile),
	 * poi controlla che sia ADMIN. Accumula in lista, decide il controller (403).
	 */
	public static List<String> verificaOperatore(Chiamante chiamante, List<String> errori)
			throws ValidazioneException {
		if (verificaChiamanteAttivo(chiamante, errori).size() > 0) {
			return errori; // null / disattivato / ruolo non leggibile: gia' respinto
		}
		if (!isOperatore(chiamante)) {
			log.debug("accesso negato al chiamante {}: operazione riservata all'operatore", chiamante.getId());
			errori.add("verificaOperatore: operazione riservata all'operatore");
		}
		return errori;
	}
}
