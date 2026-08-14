package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import javax.ws.rs.core.Response;

/**
 * Contratto REST dei Mandati.
 *
 * URL base: http://localhost:8080/banca/api/mandati
 *
 * Endpoint ESTERNO server-to-server, come le Carte: il chiamante e' una macchina
 * autenticata per RUM (il riferimento univoco ricevuto alla sottoscrizione), non
 * un Utente con emailChiamante.
 */
@Path(ApiPaths.MANDATI)
@Produces(MediaType.APPLICATION_JSON)
public interface MandatoApi {

	/** POST /api/mandati/aggiornaStato  ->  revoca il mandato individuato dal RUM (PagamentoRequestDTO nel body) */
	@POST
	@Path(ApiPaths.AGGIORNA_STATO_MANDATO)
	@Consumes(MediaType.APPLICATION_JSON)
	Response aggiornaStato(PagamentoRequestDTO richiestaDTO);
}
