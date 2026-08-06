package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ContoRequestDTO;
import javax.ws.rs.core.Response;

/**
 * Contratto REST dei Conti.
 *
 * URL base: http://localhost:8080/banca/api/conti
 */
@Path(ApiPaths.CONTI)
@Produces(MediaType.APPLICATION_JSON)
public interface ContoApi {

	/** POST /api/conti/createConto  ->  crea un nuovo conto (ContoRequestDTO nel body, senza id/saldo) */
	@POST
	@Path(ApiPaths.CREATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	Response createConto(ContoRequestDTO richiestaContoDTO);

	/** POST /api/conti/updateConto  ->  aggiorna un conto (ContoRequestDTO con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	Response updateConto(ContoRequestDTO richiestaContoDTO);

	/**
	 * POST /api/conti/disattivaConto  ->  DISATTIVA un conto per id (solo operatore).
	 * Non cancella la riga: la porta allo stato 2, quindi e' un update e non una DELETE.
	 * Id e chiamante nel body, come le altre scritture.
	 */
	@POST
	@Path(ApiPaths.DISATTIVA_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	Response disattivaConto(ContoRequestDTO richiestaContoDTO);
}
