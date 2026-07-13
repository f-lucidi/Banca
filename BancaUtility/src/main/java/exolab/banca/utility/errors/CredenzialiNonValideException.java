package exolab.banca.utility.errors;

/**
 * Credenziali di login non valide: email inesistente OPPURE password errata.
 * I due casi NON vengono distinti (per non rivelare quali email sono registrate).
 * E' una BusinessException; lo strato REST la traduce in 401 Unauthorized.
 */
public class CredenzialiNonValideException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public CredenzialiNonValideException(String message) {
		super(message);
	}

	public CredenzialiNonValideException(String message, Throwable cause) {
		super(message, cause);
	}
}
