package exolab.banca.utility.errors;

/**
 * Errore di business: un movimento in ADDEBITO (o lo storno di un accredito)
 * porterebbe il saldo del conto sotto zero, violando la regola SALDO &gt;= 0. E'
 * una BusinessException; lo strato REST la traduce in 409 Conflict (l'operazione
 * confligge con lo stato attuale del conto). Il movimento NON viene salvato.
 */
public class SaldoInsufficienteException extends BusinessException {

	private static final long serialVersionUID = 1L;

	public SaldoInsufficienteException(String message) {
		super(message);
	}

	public SaldoInsufficienteException(String message, Throwable cause) {
		super(message, cause);
	}
}
