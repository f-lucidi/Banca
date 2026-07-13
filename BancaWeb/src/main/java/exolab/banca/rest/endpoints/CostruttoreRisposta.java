package exolab.banca.rest.endpoints;

import exolab.banca.utility.dto.ResponseDTO;

/**
 * Costruisce il ResponseDTO.
 *
 * RESPONSABILITA' RIDOTTA: questo builder NON decide lo status HTTP; lo riceve
 * dal chiamante (l'endpoint ApiImpl), che lo sceglie esplicitamente nel catch
 * usando le costanti di HttpURLConnection. Cosi' leggendo un ApiImpl si capisce
 * subito quale status produce ogni ramo di errore, senza entrare qui.
 *
 * Tre metodi pubblici, due casi:
 *   - build          -> risposta positiva con dati (200 o 201)
 *   - buildMessaggio -> risposta positiva senza dati (es. delete con messaggio)
 *   - buildErrore    -> risposta negativa con messaggio di errore
 *
 * Classe di soli metodi statici: non e' un bean, non si istanzia.
 */
public final class CostruttoreRisposta {

	private CostruttoreRisposta() {
		// utility class: solo metodi statici
	}

	/**
	 * Risposta positiva con dati (success=true).
	 * Lo statusCode e' scelto dall'endpoint: 200 per letture/aggiornamenti, 201 per creazioni.
	 */
	public static ResponseDTO build(Object dati, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setData(dati);
		risposta.setStatusCode(statusCode);
		return risposta;
	}

	/** Risposta positiva senza dati, solo messaggio (success=true). */
	public static ResponseDTO buildMessaggio(String messaggio, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setMessage(messaggio);
		risposta.setStatusCode(statusCode);
		return risposta;
	}

	/** Risposta negativa (success=false). */
	public static ResponseDTO buildErrore(String messaggio, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setSuccess(false);
		risposta.setMessage(messaggio);
		risposta.setStatusCode(statusCode);
		return risposta;
	}
}
