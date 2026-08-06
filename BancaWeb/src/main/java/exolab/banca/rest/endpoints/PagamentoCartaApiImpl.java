package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.PagamentoCartaApi;

import java.net.HttpURLConnection;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint ESTERNO di pagamento con carta.
 *
 * Adapter sottile come gli altri ApiImpl: delega alla testa e mappa il TipoErrore
 * sui codici HTTP (VALIDAZIONE -> 400, VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500,
 * eccezione imprevista -> 500 generico). Lo statusCode viaggia nel ResponseDTO.
 */
public class PagamentoCartaApiImpl implements PagamentoCartaApi {
	private static final Logger log = LogManager.getLogger(PagamentoCartaApiImpl.class);

	// verifica carta + addebito sul conto: cross-aggregato, lo orchestra la testa
	@Inject
	private ICommonController commonController;

	@Override
	public Response createPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO) {
		log.debug("inizio metodo createPagamentoCarta in PagamentoCartaApiImpl");
		try {
			PagamentoCartaResponseDTO movimento = commonController.eseguiPagamentoCarta(richiestaPagamentoCartaDTO);
			// 201 Created: l'addebito e' un movimento nuovo
			return CostruttoreRisposta.build(movimento, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
