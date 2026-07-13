package exolab.banca.utility.errors;

/**
 * Errore di business: i dati in ingresso non sono validi (campo mancante,
 * id non valorizzato...). E' una BusinessException; lo strato REST la traduce
 * in 400 Bad Request.
 */
public class ValidazioneException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public ValidazioneException(String message) {
		super(message);
	}

	public ValidazioneException(String message, Throwable cause) {
		super(message, cause);
	}
}
