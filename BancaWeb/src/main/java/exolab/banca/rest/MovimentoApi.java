package exolab.banca.rest;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Movimenti.
 *
 * URL base: http://localhost:8080/banca/api/movimenti
 *
 * Stile Utente (POST con DTO nel body, tranne il getAll): il MovimentoRequestDTO
 * porta l'id nel body anche per getById e delete.
 */
@Path(ApiPaths.MOVIMENTI)
@Produces(MediaType.APPLICATION_JSON)
public interface MovimentoApi {

	/** GET /api/movimenti/getAllMovimenti  ->  tutti i movimenti */
	@GET
	@Path(ApiPaths.ALL_MOVIMENTI)
	ResponseDTO getAll();

	/** POST /api/movimenti/getMovimentoById  ->  un movimento per id (id nel body) */
	@POST
	@Path(ApiPaths.MOVIMENTO_BY_ID)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getById(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/createMovimento  ->  crea un movimento e aggiorna il saldo del conto */
	@POST
	@Path(ApiPaths.CREATE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/updateMovimento  ->  aggiorna la SOLA causale (id + causale nel body) */
	@POST
	@Path(ApiPaths.UPDATE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/deleteMovimento  ->  elimina un movimento e storna il saldo (id nel body) */
	@POST
	@Path(ApiPaths.DELETE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO delete(MovimentoRequestDTO richiestaMovimentoDTO);
}
