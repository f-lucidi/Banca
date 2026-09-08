package exolab.banca.utility.errors;

import java.net.HttpURLConnection;

/**
 * NATURA di un errore di business, portata da {@link BusinessException} come
 * campo.
 *
 * Prende il posto delle vecchie sottoclassi di BusinessException
 * (ValidazioneException, AccessoNegatoException, ViolazioneVincoloException,
 * SaldoInsufficienteException, CredenzialiNonValideException): quelle
 * esistevano solo perche' l'endpoint potesse scegliere lo status HTTP con un
 * catch dedicato, e per quel lavoro un campo basta. Il risultato e' che ogni
 * ApiImpl ha DUE catch invece di sei, e la tabella tipo -> status vive in un
 * posto solo ({@code CostruttoreRisposta}).
 *
 * NOTA: i valori qui NON nominano codici HTTP. Sono nature di DOMINIO, e
 * BancaUtility non deve sapere che esiste HTTP: la traduzione in
 * 400/401/403/404/409/500 e' un mestiere dello strato REST, l'unico che conosce
 * il protocollo. Cosi' un domani lo stesso errore puo' diventare un codice
 * diverso senza toccare la logica.
 *
 * DUE ECCEZIONI alla regola, entrambe giustificate da un uso come TIPO Java
 * dentro la logica, mai dalla scelta di uno status:
 * <ul>
 * <li>{@link EntitaNonTrovataException}, l'unica che viene CATTURATA dentro la
 * logica (le *Validation la usano per trattare l'assenza come esito normale):
 * li' serve il dispatch sul tipo che solo un catch di Java sa fare;</li>
 * <li>{@link ValidazioneException}, che viene LANCIATA dalle *Validation, le
 * quali prima ritornavano la lista degli errori e lasciavano al controller il
 * compito - ripetuto in 14 punti identici - di decidere se e cosa
 * lanciare.</li>
 * </ul>
 * Entrambe portano comunque il loro tipo ({@link #NON_TROVATO} e
 * {@link #VALIDAZIONE}), quindi l'endpoint le gestisce come tutte le altre,
 * senza un catch dedicato.
 */
public enum TipoErrore {

	/** Dati in ingresso non validi: campo mancante, formato sbagliato, id nullo. */
	VALIDAZIONE(HttpURLConnection.HTTP_BAD_REQUEST),

	/**
	 * La risorsa richiesta non esiste a DB. Portato da EntitaNonTrovataException.
	 */
	NON_TROVATO(HttpURLConnection.HTTP_NOT_FOUND),

	/**
	 * Vincolo del DB violato (unique, FK, NOT NULL) o stato che impedisce
	 * l'operazione.
	 */
	VIOLAZIONE_VINCOLO(HttpURLConnection.HTTP_CONFLICT),

	/** Il chiamante non ha i permessi per l'operazione, o opera su dati altrui. */
	ACCESSO_NEGATO(HttpURLConnection.HTTP_FORBIDDEN),

	/**
	 * Fondi non capienti per il movimento richiesto. Stesso 409 di
	 * VIOLAZIONE_VINCOLO, e non e' una svista: in entrambi i casi la richiesta e'
	 * ben formata e legittima, e' lo STATO della risorsa a non permettere
	 * l'operazione.
	 */
	SALDO_INSUFFICIENTE(HttpURLConnection.HTTP_CONFLICT),

	/** Email o password non corrette al login. */
	CREDENZIALI_NON_VALIDE(HttpURLConnection.HTTP_UNAUTHORIZED),

	/** Errore tecnico o imprevisto: e' il default di BusinessException. */
	TECNICO(HttpURLConnection.HTTP_INTERNAL_ERROR),

	/**
	 * Operazione riconosciuta ma non ancora implementata: lo switch dei pagamenti
	 * la usa per i tipi ancora da costruire (RID, accredito, e quelli in
	 * lavorazione). La richiesta e' valida - per questo non e' un 400 - manca il
	 * codice dietro.
	 */
	NON_IMPLEMENTATO(HttpURLConnection.HTTP_NOT_IMPLEMENTED),

	NON_ACCETTATO(HttpURLConnection.HTTP_NOT_ACCEPTABLE),

	/**
	 * Precondizione non soddisfatta: l'operazione presuppone una risorsa che non
	 * c'e'. Usato dalla conferma pagamento carta quando non esiste alcun pending
	 * (IN_ELABORAZIONE) per quella carta -> 412.
	 */
	PRECONDIZIONE_FALLITA(HttpURLConnection.HTTP_PRECON_FAILED),

	/**
	 * Servizio temporaneamente non disponibile: il batch dello scheduler tiene il
	 * lock in scrittura e la richiesta non ha preso il turno entro il timeout. Non
	 * e' un rifiuto ne' un guasto: e' "riprova a breve" -> 503.
	 */
	SERVIZIO_NON_DISPONIBILE(HttpURLConnection.HTTP_UNAVAILABLE);

	/**
	 * Codice HTTP della natura, dichiarato qui accanto al nome invece che in uno
	 * switch altrove. Cosi' la corrispondenza non la "calcola" nessuno - ne' il
	 * controller ne' l'endpoint - ed e' impossibile aggiungere un valore all'enum
	 * dimenticando di mapparlo: il compilatore pretende il codice nel costruttore.
	 */
	private final int statusCode;

	TipoErrore(int statusCode) {
		this.statusCode = statusCode;
	}

	public int getStatusCode() {
		return statusCode;
	}
}
