package exolab.banca.utility.dto;

/**
 * Corpo di ogni risposta REST dell'applicazione.
 *
 * Gli endpoint restituiscono SEMPRE HTTP 200; l'esito reale viaggia qui dentro:
 *   - success=true  -> operazione riuscita (data porta il risultato)
 *   - success=false -> operazione fallita  (message porta la descrizione dell'errore)
 *   - statusCode    -> codice HTTP semantico (da HttpURLConnection), letto dal
 *                      frontend per distinguere 200 / 404 / 400 / 409 / 500 ecc.
 */
public class ResponseDTO {

	private Object data;
	private String message;
	/** Codice HTTP semantico (costanti in HttpURLConnection): int puro, no enum. */
	private int statusCode;
	private boolean success = true;

	public Object getData() {
		return data;
	}
	public void setData(Object data) {
		this.data = data;
	}

	public String getMessage() {
		return message;
	}
	public void setMessage(String message) {
		this.message = message;
	}

	public int getStatusCode() {
		return statusCode;
	}
	public void setStatusCode(int statusCode) {
		this.statusCode = statusCode;
	}

	public boolean isSuccess() {
		return success;
	}
	public void setSuccess(boolean success) {
		this.success = success;
	}
}
