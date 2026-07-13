package exolab.banca.utility.errors;

/**
 * Errore di business: violazione di un vincolo di persistenza (chiave unica,
 * foreign key, NOT NULL...). E' una BusinessException; lo strato REST la traduce
 * in 409 Conflict.
 */
public class ViolazioneVincoloException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public ViolazioneVincoloException(String message) {
		super(message);
	}

	public ViolazioneVincoloException(String message, Throwable cause) {
		super(message, cause);
	}
}
