package exolab.banca.controller.policy;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.UtenteController;
import exolab.banca.controller.converter.UtenteConverter;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.RuoloCostanti;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * AUTORIZZAZIONE, in un posto solo e per UN solo entrypoint:
 * {@link #identifica} rilegge il chiamante da DB, ne calcola il ruolo e lo
 * restituisce come {@link Chiamante} - un oggetto che porta identita' e ruolo
 * gia' risolti. Le due regole di permesso che li usano,
 * {@link #verificaPuoOperareSu} e {@link #verificaOperatore}, vivono qui
 * accanto, non sul Chiamante. Prendono il posto delle vecchie
 * annotazioni @SoloAdmin/@Autenticato e del filtro che le leggeva: qui non c'e'
 * niente di implicito, e' il controller che chiede.
 *
 * Le verifiche NON tornano a DB: sono letture pure sul chiamante gia' risolto
 * (ruolo, id). Il controller risolve UNA volta con identifica e poi verifica
 * quante volte serve, senza una seconda query per la stessa riga.
 *
 * Il chiamante si rilegge SEMPRE da DB partendo dalla sola email che il client
 * dichiara (emailChiamante): il ruolo su cui si decide deve venire dal
 * database, altrimenti basterebbe scrivere ADMIN nel body per diventarlo. Avere
 * un chiamante risolto vale gia' come "autenticato": email sconosciuta -> 403.
 *
 * Come le *Validation, legge dal {@link UtenteRepository} sulla SqlSession che
 * riceve come parametro: cosi' la puo' usare sia la testa sia un tentacolo
 * autonomo, ciascuno con la sessione che possiede.
 *
 * Utility class: solo metodi statici. Le respinte LANCIANO una
 * {@link BusinessException} con {@link TipoErrore#ACCESSO_NEGATO} (403), come
 * ogni altra regola che respinge una richiesta: l'autorizzazione e' una
 * validazione anche lei, cambia solo la natura dell'errore - non "i dati che
 * hai mandato sono sbagliati" (400) ma "i dati vanno bene, sei tu che non puoi"
 * (403).
 *
 * Prima {@link #verificaPuoOperareSu} era un predicato booleano e il 403 lo
 * lanciava il controller. Ma tutti e quattro i chiamanti facevano la STESSA
 * trasformazione, con lo stesso messaggio: undici blocchi identici sparsi nei
 * controller (quattro sul titolare, sette sul ruolo operatore) che ora vivono
 * qui, in due metodi.
 *
 * Resta booleano solo cio' che serve a DECIDERE e non a negare:
 * {@code Chiamante.isOperatore()}, che quattro punti usano per scegliere quale
 * meta' dei dati comporre, e {@code ContoValidation.isVisibileAlCliente}, che
 * filtra una lista. La differenza e' netta: chi nega lancia, chi sceglie
 * ritorna un booleano.
 */
public class AutorizzazioneValidator {
	private static final Logger log = LogManager.getLogger(AutorizzazioneValidator.class);

	private AutorizzazioneValidator() {
		// utility class: solo metodi statici
	}

	/**
	 * UNICO ENTRYPOINT: rilegge il chiamante da DB dalla sua email, ruolo e stato
	 * inclusi, e lo restituisce come {@link Chiamante} pronto a rispondere "cosa
	 * posso fare". E' il punto da cui passa ogni autorizzazione.
	 *
	 * Email assente/sconosciuta o utente DISATTIVATO -> BusinessException con
	 * ACCESSO_NEGATO (403): non c'e' nessun chiamante da autorizzare. Sola lettura
	 * sulla sessione del chiamante: NON committa e NON chiude.
	 *
	 * Dichiara {@code BusinessException} e non {@code ValidazioneException} perche'
	 * ne puo' uscire anche un errore TECNICO del repository (DB irraggiungibile),
	 * che deve restare un 500.
	 *
	 * Qui si nega anche all'utente DISATTIVATO, e non solo nel login: il client
	 * tiene l'email in sessione, quindi chi era gia' dentro continuerebbe a operare
	 * fino al prossimo accesso. Passando di qui OGNI operazione autenticata, la
	 * disattivazione ha effetto immediato senza doverla ricordare in ogni
	 * controller.
	 *
	 * 403 UNIFORME, come il 401 di {@link UtenteValidation#validaCongruenza}: email
	 * assente, email sconosciuta e utente disattivato danno lo STESSO messaggio. La
	 * ragione e' che emailChiamante la dichiara il client, senza password: un
	 * messaggio "utente disattivato" direbbe a chiunque provi email a caso che
	 * quell'account esiste ed e' stato chiuso, cioe' proprio cio' che il login
	 * tace. La distinzione resta nel log, che sta sul server e non torna al
	 * chiamante.
	 * 
	 * @return
	 * @throws BusinessException
	 */
	public static List<String> verificaRuoloEAttivazione(Utente utenteDaVerificare, List<String> errori) throws ValidazioneException {
		try {
			log.debug("identifico il chiamante: {}", utenteDaVerificare);
			// 403 UNIFORME: email assente, sconosciuta, utente disattivato o ruolo non
			// leggibile danno lo STESSO messaggio - emailChiamante la dichiara il client
			// senza password, un messaggio specifico rivelerebbe l'esistenza dell'account.
			// La distinzione resta nel log, sul server. NIENTE try/catch: le respinte
			// lanciano ACCESSO_NEGATO (403); il guasto tecnico di findByEmail propaga come
			// 500 - non lo incarto perche' avrebbe lo stesso tipo Java delle respinte e le
			// trasformerebbe anch'esse in 500.
			if (null == utenteDaVerificare) {
				log.debug("accesso negato a: utente non valorizzato");
				errori.add("identifica: utente non valorizzato");
				return errori;
			}

			else if (UtenteValidation.isDisattivato(utenteDaVerificare)) {
				log.debug("accesso negato a {}: utente disattivato", utenteDaVerificare);
				errori.add("identifica: utente non trovato");
				return errori;
			}
			// UtenteResponseDTO utenteDTO =
			// UtenteConverter.convertiUtenteInResponse(utenteDaVerificare);
			// il RUOLO deve essere LEGGIBILE: e' cio' da cui si ricava operatore. Se il
			// join
			// non l'ha agganciato (o la descrizione e' vuota) operatore sarebbe un
			// indovinello: meglio negare 403 qui, in un punto solo, che consegnare un
			// Chiamante ambiguo su cui ogni verifica a valle si fiderebbe di un flag a
			// caso.
			else if (null == utenteDaVerificare.getRuolo() || null == utenteDaVerificare.getRuolo().getDescrizione()) {
				log.debug("accesso negato a {}: ruolo non leggibile", utenteDaVerificare);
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
	 * idProprietario? L'operatore sempre, il cliente solo su se stesso. Se non
	 * puo', LANCIA 403.
	 *
	 * idProprietario va ricavato dalla risorsa GIA' RILETTA da DB (es.
	 * {@code contoMittente.getUtente().getId()}), mai da un id che arriva dal
	 * client: altrimenti basterebbe dichiararsi proprietari di se' per passare.
	 */
	public static List<String> verificaAutorizzazioneRuolo(Utente chiamante, Integer idProprietario,
			List<String> errori) throws ValidazioneException {
		try {
			boolean consentito = chiamante.getRuolo().getDescrizione().equalsIgnoreCase(RuoloCostanti.ADMIN)
					|| (null != idProprietario && idProprietario.equals(chiamante.getId()));
			if (!consentito) {
				log.debug("accesso negato a {}: non puo' operare sulla risorsa di {}", chiamante.getEmail(),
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
	public static boolean isOperatore(Utente utente) {
		return null != utente && null != utente.getRuolo() && null != utente.getRuolo().getDescrizione()
				&& RuoloCostanti.ADMIN.equalsIgnoreCase(utente.getRuolo().getDescrizione().trim());
	}

	/**
	 * VERIFICA (respinta): l'operazione e' riservata all'operatore. Prima passa da
	 * {@link #verificaRuoloEAttivazione} (utente valido, attivo, ruolo leggibile),
	 * poi controlla che sia ADMIN. Accumula in lista, decide il controller (403).
	 */
	public static List<String> verificaOperatore(Utente utenteDaVerificare, List<String> errori)
			throws ValidazioneException {
		if (verificaRuoloEAttivazione(utenteDaVerificare, errori).size() > 0) {
			return errori; // null / disattivato / ruolo non leggibile: gia' respinto
		}
		if (!isOperatore(utenteDaVerificare)) {
			log.debug("accesso negato a {}: operazione riservata all'operatore", utenteDaVerificare.getEmail());
			errori.add("verificaOperatore: operazione riservata all'operatore");
		}
		return errori;
	}
}
