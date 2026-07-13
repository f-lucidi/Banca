package exolab.banca.rest;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.model.Ruolo;
import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Ruoli.
 *
 * URL base: http://localhost:8080/banca/api/ruoli
 */
@Path(ApiPaths.RUOLI)
@Produces(MediaType.APPLICATION_JSON)
public interface RuoloApi {

	/** GET /api/ruoli/getAllRuoli  ->  tutti i ruoli */
	@GET
	@Path(ApiPaths.ALL_RUOLI)
	ResponseDTO getAll();

	/** GET /api/ruoli/getRuoloById/{id}  ->  un ruolo per id */
	@GET
	@Path(ApiPaths.RUOLO_BY_ID + "/{id}")
	ResponseDTO getById(@PathParam("id") Integer id);

	/** POST /api/ruoli/createRuolo  ->  crea un nuovo ruolo (ruolo nel body) */
	@POST
	@Path(ApiPaths.CREATE_RUOLO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(Ruolo ruolo);

	/** POST /api/ruoli/updateRuolo  ->  aggiorna un ruolo esistente (ruolo con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_RUOLO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(Ruolo ruolo);

	/** DELETE /api/ruoli/deleteRuolo/{id}  ->  elimina un ruolo per id */
	@DELETE
	@Path(ApiPaths.DELETE_RUOLO + "/{id}")
	ResponseDTO delete(@PathParam("id") Integer id);
}
