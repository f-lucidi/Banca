package exolab.banca.rest.endpoints;

import java.net.HttpURLConnection;

import javax.ws.rs.core.Response;

import exolab.banca.utility.dto.ResponseDTO;
// TipoErrore non e' usato dal codice, solo dai {@link} del javadoc: l'import serve
// perche' quei riferimenti restino navigabili
import exolab.banca.utility.errors.TipoErrore;

/**
 * Costruisce la Response JAX-RS ({@code javax.ws.rs.core.Response}).
 *
 * Da qui esce lo STATUS HTTP VERO: {@code Response.status(statusCode)} porta il
 * codice reale (200/201/400/404/409/500) nella riga di stato HTTP, non piu' solo
 * dentro il body. La {@link ResponseDTO} resta l'ENTITY (il corpo JSON): trasporta
 * i dati sui casi positivi e il messaggio su quelli negativi. In transizione tiene
 * ancora {@code success}/{@code statusCode} nel body, cosi' il frontend che li legge
 * continua a funzionare finche' non passa alla gestione via status HTTP + catch.
 *
 * Sui casi POSITIVI lo status lo riceve dal chiamante (200 per letture e
 * aggiornamenti, 201 per creazioni): leggendo un ApiImpl si vede subito cosa produce.
 *
 * Sui casi NEGATIVI l'endpoint passa lo status che l'eccezione si porta dietro:
 * {@code eccezione.getTipo().getStatusCode()}. La corrispondenza natura -> codice e'
 * dichiarata in {@link TipoErrore} accanto al nome di ogni valore, non si calcola qui.
 *
 * DUE metodi pubblici, distinti solo da cosa mettono nell'envelope:
 *   - build         -> Response con DATI (200 o 201)
 *   - buildRisposta -> Response di solo MESSAGGIO; l'esito (success) lo deduce dallo
 *                      statusCode, quindi vale sia per i casi positivi (es. delete
 *                      riuscita) sia per quelli negativi. E' l'unica via per gli
 *                      errori: sia il ramo BusinessException sia il catch (Exception)
 *                      finale passano di qui, e la simmetria fra i due si legge.
 *
 * Classe di soli metodi statici: non e' un bean, non si istanzia.
 */
public final class CostruttoreRisposta {

	private CostruttoreRisposta() {
		// utility class: solo metodi statici
	}

	/**
	 * Risposta positiva con dati (success=true): status HTTP = statusCode (200/201),
	 * entity = busta con i dati.
	 */
	public static Response build(Object dati, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setData(dati);
		risposta.setStatusCode(statusCode);
		return Response.status(statusCode).entity(risposta).build();
	}

	/**
	 * Risposta di solo MESSAGGIO, positiva o negativa: status HTTP = statusCode,
	 * entity = busta con il messaggio. success=false quando lo status e' >= 400.
	 */
	public static Response buildRisposta(String messaggio, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setMessage(messaggio);
		risposta.setStatusCode(statusCode);
		if (statusCode >= HttpURLConnection.HTTP_BAD_REQUEST) {
			risposta.setSuccess(false);
		}
		return Response.status(statusCode).entity(risposta).build();
	}

}
