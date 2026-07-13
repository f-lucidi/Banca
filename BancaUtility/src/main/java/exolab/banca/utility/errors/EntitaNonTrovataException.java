package exolab.banca.utility.errors;

/**
 * Errore di business: la risorsa richiesta non esiste a DB (lookup per id
 * fallito). E' una BusinessException; lo strato REST la traduce in 404 Not Found.
 */
public class EntitaNonTrovataException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public EntitaNonTrovataException(String message) {
		super(message);
	}

	public EntitaNonTrovataException(String message, Throwable cause) {
		super(message, cause);
	}
}
