package exolab.banca.utility.errors;

/**
 * Eccezione applicativa per gli errori di business, propagata lungo tutta la
 * catena (repository -> controller -> REST).
 *
 * Estende Exception passando messaggio ed eventuale causa a super(...), cosi'
 * getMessage() e lo stack della causa tecnica funzionano senza campi custom.
 *
 * La NATURA dell'errore viaggia nel campo {@link TipoErrore}, non nel tipo Java:
 * e' l'endpoint a leggerlo ({@code CostruttoreRisposta.buildErrore}) per scegliere
 * lo status HTTP. Prima ogni natura era una sottoclasse e ogni ApiImpl aveva una
 * catena di sei catch identici tranne che per la costante di status.
 *
 * I due costruttori SENZA tipo restano e valgono {@link TipoErrore#TECNICO} (-> 500):
 * sono i circa 79 punti che incartano un errore tecnico ("Errore durante l'operazione
 * X", eccezione), che non avevano una sottoclasse nemmeno prima e non cambiano.
 */
public class BusinessException extends Exception {

	private static final long serialVersionUID = 1L;

	/** Natura dell'errore: mai null, e' il discriminante letto dallo strato REST. */
	private final TipoErrore tipo;

	/** Errore TECNICO con solo messaggio. */
	public BusinessException(String message) {
		this(TipoErrore.TECNICO, message, null);
	}

	/** Errore TECNICO che incarta una causa, preservandone lo stack. */
	public BusinessException(String message, Throwable cause) {
		this(TipoErrore.TECNICO, message, cause);
	}

	/** Errore di business con natura esplicita (validazione, accesso negato, ...). */
	public BusinessException(TipoErrore tipo, String message) {
		this(tipo, message, null);
	}

	/** Errore di business con natura esplicita e causa tecnica. */
	public BusinessException(TipoErrore tipo, String message, Throwable cause) {
		super(message, cause);
		// difensiva: un tipo nullo diventerebbe un NullPointerException nello switch
		// dello strato REST, cioe' un 500 al posto dell'errore vero
		this.tipo = null == tipo ? TipoErrore.TECNICO : tipo;
	}

	public TipoErrore getTipo() {
		return tipo;
	}
}
