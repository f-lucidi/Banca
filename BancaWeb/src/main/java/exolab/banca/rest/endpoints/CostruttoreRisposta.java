package exolab.banca.rest.endpoints;

import java.net.HttpURLConnection;

import exolab.banca.utility.dto.ResponseDTO;
// TipoErrore non e' usato dal codice, solo dai {@link} del javadoc: l'import serve
// perche' quei riferimenti restino navigabili
import exolab.banca.utility.errors.TipoErrore;

/**
 * Costruisce il ResponseDTO.
 *
 * Sui casi POSITIVI lo status lo riceve dal chiamante (200 per letture e
 * aggiornamenti, 201 per creazioni): leggendo un ApiImpl si vede subito cosa
 * produce, senza entrare qui.
 *
 * Sui casi NEGATIVI l'endpoint passa lo status che l'eccezione si porta dietro:
 * {@code eccezione.getTipo().getStatusCode()}. La corrispondenza natura -> codice non
 * si calcola piu' da nessuna parte, e' dichiarata in {@link TipoErrore} accanto al
 * nome di ogni valore. Prima la scelta era ripetuta in ogni ApiImpl, con una catena
 * di sei catch per metodo, uno per sottoclasse di BusinessException; poi era uno
 * switch qui dentro; ora non c'e' piu' nessuno switch da nessuna parte.
 *
 * DUE metodi pubblici, distinti solo da cosa mettono nell'envelope:
 *   - build         -> risposta con DATI (200 o 201)
 *   - buildRisposta -> risposta di solo MESSAGGIO; l'esito (success) lo deduce dallo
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
	 * Risposta positiva con dati (success=true).
	 * Lo statusCode e' scelto dall'endpoint: 200 per letture/aggiornamenti, 201 per creazioni.
	 */
	public static ResponseDTO build(Object dati, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setData(dati);
		risposta.setStatusCode(statusCode);
		return risposta;
	}

	/**
	 * Risposta di solo MESSAGGIO, positiva o negativa
	
	 */
	public static ResponseDTO buildRisposta(String messaggio, int statusCode) {
		ResponseDTO risposta = new ResponseDTO();
		risposta.setMessage(messaggio);
		risposta.setStatusCode(statusCode);
		if (statusCode >= HttpURLConnection.HTTP_BAD_REQUEST) {
			risposta.setSuccess(false);
		}
		return risposta;
	}

}
