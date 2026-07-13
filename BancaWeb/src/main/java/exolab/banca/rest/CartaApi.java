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
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST delle Carte.
 *
 * URL base: http://localhost:8080/banca/api/carte
 */
@Path(ApiPaths.CARTE)
@Produces(MediaType.APPLICATION_JSON)
public interface CartaApi {

	/** GET /api/carte/getAllCarte  ->  tutte le carte */
	@GET
	@Path(ApiPaths.ALL_CARTE)
	ResponseDTO getAll();

	/** GET /api/carte/getCartaById/{id}  ->  una carta per id */
	@GET
	@Path(ApiPaths.CARTA_BY_ID + "/{id}")
	ResponseDTO getById(@PathParam("id") Integer id);

	/** POST /api/carte/createCarta  ->  crea una nuova carta (CartaRequestDTO nel body, senza id) */
	@POST
	@Path(ApiPaths.CREATE_CARTA)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(CartaRequestDTO richiestaCartaDTO);

	/** POST /api/carte/updateCarta  ->  aggiorna una carta (CartaRequestDTO con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_CARTA)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(CartaRequestDTO richiestaCartaDTO);

	/** DELETE /api/carte/deleteCarta/{id}  ->  elimina una carta per id */
	@DELETE
	@Path(ApiPaths.DELETE_CARTA + "/{id}")
	ResponseDTO delete(@PathParam("id") Integer id);
}
