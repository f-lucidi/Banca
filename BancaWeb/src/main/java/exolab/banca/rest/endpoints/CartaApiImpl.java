package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.CartaApi;

import java.net.HttpURLConnection;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICartaController;
import exolab.banca.utility.dto.CartaRequestDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint delle Carte.
 *
 * Come gli altri ApiImpl: DTO al confine e mapping TipoErrore -> HTTP, letto dalla
 * BusinessException catturata: VALIDAZIONE -> 400, NON_TROVATO -> 404,
 * VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500.
 */
public class CartaApiImpl implements CartaApi {
	private static final Logger log = LogManager.getLogger(CartaApiImpl.class);

	@Inject
	private ICartaController cartaController;

	@Override
	public Response creaCarta(CartaRequestDTO richiestaCartaDTO) {
		log.debug("inizio metodo creaCarta in CartaApiImpl");
		try {
			cartaController.creaCarta(richiestaCartaDTO);
			// 201 Created: solo messaggio, il frontend legge success/message (non i dati)
			return CostruttoreRisposta.buildRisposta("Carta creata correttamente", HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
