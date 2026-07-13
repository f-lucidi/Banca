package exolab.banca.utility.errors;

/**
 * Eccezione applicativa per gli errori di business, propagata lungo tutta la
 * catena (repository -> controller -> REST).
 *
 * Estende Exception passando messaggio ed eventuale causa a super(...), cosi'
 * getMessage() e lo stack della causa tecnica funzionano senza campi custom.
 * Lo strato REST la traduce in 500 Internal Server Error.
 */
public class BusinessException extends Exception {

	private static final long serialVersionUID = 1L;

	/** Errore con solo messaggio (es. esito di una validazione). */
	public BusinessException(String message) {
		super(message);
	}

	/** Errore che incarta una causa tecnica, preservandone lo stack. */
	public BusinessException(String message, Throwable cause) {
		super(message, cause);
	}
}
