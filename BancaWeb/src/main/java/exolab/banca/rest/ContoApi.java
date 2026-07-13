package exolab.banca.rest;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Conti.
 *
 * URL base: http://localhost:8080/banca/api/conti
 */
@Path(ApiPaths.CONTI)
@Produces(MediaType.APPLICATION_JSON)
public interface ContoApi {

	/** GET /api/conti/getAllConti  ->  tutti i conti */
	@GET
	@Path(ApiPaths.ALL_CONTI)
	ResponseDTO getAll();

	/** GET /api/conti/getContoById/{id}  ->  un conto per id */
	@GET
	@Path(ApiPaths.CONTO_BY_ID + "/{id}")
	ResponseDTO getById(@PathParam("id") Integer id);

	/** POST /api/conti/createConto  ->  crea un nuovo conto (ContoRequestDTO nel body, senza id/saldo) */
	@POST
	@Path(ApiPaths.CREATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(ContoRequestDTO richiestaContoDTO);

	/** POST /api/conti/updateConto  ->  aggiorna un conto (ContoRequestDTO con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(ContoRequestDTO richiestaContoDTO);

	/** DELETE /api/conti/deleteConto/{id}  ->  elimina un conto per id */
	@DELETE
	@Path(ApiPaths.DELETE_CONTO + "/{id}")
	ResponseDTO delete(@PathParam("id") Integer id);
}
