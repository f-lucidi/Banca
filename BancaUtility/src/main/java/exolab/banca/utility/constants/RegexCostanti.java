package exolab.banca.utility.constants;

/**
 * Regex di validazione centralizzate (come {@link ApiPaths} per i path REST).
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code RegexCostanti.CVV}), mai con {@code implements}.
 * Le classi di validazione compilano il {@code Pattern} a partire da queste stringhe.
 */
public interface RegexCostanti {

	// ─────────────────────────────────────────────────────────────────────────
	// CARTA: le tre regex che seguono NON sono ancora usate da nessuna
	// validazione, ed e' voluto - non sono avanzi di refactoring.
	//
	// Dell'aggregato Carta esistono gia' model, mapper, repository, converter e
	// CartaResponseDTO; mancano CartaRequestDTO, CartaValidation e il controller,
	// cioe' la meta' in SCRITTURA. Serviranno all'endpoint di incasso pagamenti
	// da API esterne: quando arrivera', la validazione di formato e' gia' qui.
	//
	// Prima di cancellarle perche' "non le chiama nessuno", leggi questo commento.
	// ─────────────────────────────────────────────────────────────────────────

	/**
	 * CVV: esattamente 3 cifre. Rispecchia il vincolo CHECK chk_cvv sul DB.
	 *
	 * ATTENZIONE per quando si implementera' l'incasso: il CVV si VALIDA ma non si
	 * PERSISTE (ne' si scrive nei log). Le regole PCI-DSS ne vietano la
	 * conservazione dopo l'autorizzazione, quindi la colonna CVV andra' tolta e il
	 * valore usato solo in transito verso il circuito. CartaResponseDTO gia' non lo
	 * espone, come UtenteResponseDTO fa con la password.
	 */
	String CVV = "^[0-9]{3}$";

	/**
	 * PIN: esattamente 5 cifre. La colonna PIN e' VARCHAR2(5); a DB non
	 * c'e' un CHECK sul PIN (a differenza del CVV). Non ancora usata: vedi il blocco qui
	 * sopra. Vale l'avvertenza del CVV - in un sistema reale il PIN non si conserva in chiaro.
	 */
	String PIN = "^[0-9]{5}$";

	/**
	 * Numero carta: da 13 a 19 cifre (colonna NUMERO_CARTA VARCHAR2(19)), l'intervallo
	 * che copre i circuiti piu' diffusi. Non ancora usata: vedi il blocco qui sopra.
	 *
	 * Valida la sola LUNGHEZZA: non verifica la cifra di controllo di Luhn, che non e'
	 * esprimibile con una regex e andrebbe in un metodo a parte della futura
	 * CartaValidation.
	 */
	String NUMERO_CARTA = "^[0-9]{13,19}$";

	/**
	 * Scadenza carta, formato MM/AAAA (es. 12/2028): mese 01-12, anno 4 cifre. Valida
	 * la sola FORMA; il confronto mese/anno con la carta e la non-scadenza li fa la
	 * futura CartaValidation.
	 */
	String DATA_SCADENZA = "^(0[1-9]|1[0-2])/[0-9]{4}$";

	/**
	 * Nome/cognome: una o piu' lettere di QUALSIASI lingua ({@code \p{L}} e' Unicode,
	 * quindi accetta accenti e alfabeti non latini - Jose', Niccolo', Muller, Li),
	 * piu' spazio e apostrofo per i nomi composti (O'Brien, De Luca). Il trattino
	 * NON e' ammesso.
	 *
	 * ESCLUDE cifre e simboli: "Mario123" o "!!!" non sono nomi. Il lookahead
	 * {@code (?=.*\p{L})} pretende ALMENO una lettera, cosi' una stringa di soli spazi
	 * o apostrofi ("''") non passa. La LUNGHEZZA non e' qui: la controlla a parte
	 * UtenteValidation, per poter dire "troppo lungo" invece di un generico "non valido".
	 */
	String NOME = "^(?=.*\\p{L})[\\p{L} ']+$";

	/** Email: parte locale @ dominio . estensione (>= 2 lettere). Come Libreria. */
	String EMAIL = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

	/** CF italiano: 6 lettere, 2 cifre, 1 lettera, 2 cifre, 1 lettera, 3 cifre, 1 lettera (16 caratteri). Come Libreria. */
	String CF = "^[A-Za-z]{6}[0-9]{2}[A-Za-z][0-9]{2}[A-Za-z][0-9]{3}[A-Za-z]$";

	/**
	 * IBAN italiano: IT + 2 cifre di controllo + CIN (1 lettera) + ABI (5 cifre) +
	 * CAB (5 cifre) + numero conto (12 alfanumerici MAIUSCOLI). 27 caratteri esatti,
	 * ci sta in VARCHAR2(34).
	 *
	 * Solo MAIUSCOLE nel BBAN (niente [a-z]): un IBAN vero non ha minuscole, e senza
	 * questo vincolo un "...123456ddd" passava come conto alfanumerico legittimo.
	 * Lunghezza FISSA a 27 e non 11-30: l'IBAN IT ha una sola lunghezza possibile.
	 */
	String IBAN = "^IT[0-9]{2}[A-Z][0-9]{10}[A-Z0-9]{12}$";

	// ─────────────────────────────────────────────────────────────────────────
	// PAGAMENTI: regex dei codici che arrivano dalle form di ricarica, F24 e
	// bollettino. Validano il solo FORMATO; l'esistenza/coerenza sostanziale
	// (gestore in whitelist, ente a DB, IUV gia' pagato) sta nelle *Validation.
	// ─────────────────────────────────────────────────────────────────────────

	/**
	 * Numero di telefono cellulare italiano: prefisso +39 opzionale, poi un 3 e
	 * altre 8-9 cifre (es. 3331234567). String, non numerico: il + e gli eventuali
	 * zeri non sono aritmetica.
	 */
	String NUMERO_TELEFONO = "^(\\+39)?3[0-9]{8,9}$";

	/**
	 * RECAPITO telefonico dell'utente (colonna UTENTE.NUMERO_TELEFONO): + opzionale,
	 * poi cifre e separatori usuali (spazi, punti, trattini, slash, parentesi). Fisso o
	 * mobile, formattato o no: "+39 06 1234567", "3331112233", "06/1234567",
	 * "(06) 1234567". Diverso da {@link #NUMERO_TELEFONO}, che e' il SOLO mobile del
	 * destinatario ricarica. Il lookahead {@code (?=.*[0-9])} pretende ALMENO una cifra,
	 * cosi' una stringa di soli separatori ("---") non passa. Max 20 caratteri (la
	 * LUNGHEZZA la controlla a parte UtenteValidation, per dire "troppo lungo").
	 */
	String TELEFONO_CONTATTO = "^\\+?(?=.*[0-9])[0-9 ()./-]{5,20}$";

	/**
	 * IUV (Identificativo Univoco Versamento) del bollettino PagoPA: sequenza di
	 * ESATTAMENTE 18 cifre. Rispecchia il vincolo di lunghezza/UNIQUE sul DB.
	 */
	String IUV = "^[0-9]{18}$";

	/** Codice tributo dell'F24: esattamente 4 cifre (es. 1001). */
	String CODICE_TRIBUTO = "^[0-9]{4}$";

	/**
	 * Codice fiscale dell'ente creditore/destinatario: 11 cifre (forma numerica di
	 * PA e persone giuridiche), diversa dal {@link #CF} a 16 caratteri delle persone
	 * fisiche.
	 */
	String CF_ENTE = "^[0-9]{11}$";
}
