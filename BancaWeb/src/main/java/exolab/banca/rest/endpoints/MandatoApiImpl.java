package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.MandatoApi;

import java.net.HttpURLConnection;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.IMandatoController;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei Mandati.
 *
 * Come gli altri ApiImpl: DTO al confine e mapping TipoErrore -> HTTP, letto dalla
 * BusinessException catturata: VALIDAZIONE -> 400, NON_TROVATO -> 404,
 * VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500.
 */
public class MandatoApiImpl implements MandatoApi {
	private static final Logger log = LogManager.getLogger(MandatoApiImpl.class);

	@Inject
	private IMandatoController mandatoController;

	@Override
	public Response aggiornaStato(PagamentoRequestDTO richiestaDTO) {
		log.debug("inizio metodo aggiornaStato in MandatoApiImpl");
		try {
			mandatoController.aggiornaStatoMandato(richiestaDTO);
			// 200 OK: solo messaggio (l'update non restituisce dati), come disattivaConto
			return CostruttoreRisposta.buildRisposta("Mandato revocato correttamente",
					HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
