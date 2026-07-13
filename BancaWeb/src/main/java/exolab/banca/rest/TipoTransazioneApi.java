package exolab.banca.rest;

import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei TipoTransazione.
 *
 * URL base: http://localhost:8080/banca/api/tipiTransazione
 */
@Path(ApiPaths.TIPI_TRANSAZIONE)
@Produces(MediaType.APPLICATION_JSON)
public interface TipoTransazioneApi {

	/** GET /api/tipiTransazione/getAllTipi  ->  tutti i tipi transazione */
	@GET
	@Path(ApiPaths.ALL_TIPI)
	ResponseDTO getAll();

	/** GET /api/tipiTransazione/getTipoById/{id}  ->  un tipo transazione per id */
	@GET
	@Path(ApiPaths.TIPO_BY_ID + "/{id}")
	ResponseDTO getById(@PathParam("id") Integer id);

	/** POST /api/tipiTransazione/createTipo  ->  crea un nuovo tipo transazione (nel body) */
	@POST
	@Path(ApiPaths.CREATE_TIPO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(TipoTransazione tipoTransazione);

	/** POST /api/tipiTransazione/updateTipo  ->  aggiorna un tipo transazione (con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_TIPO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(TipoTransazione tipoTransazione);

	/** DELETE /api/tipiTransazione/deleteTipo/{id}  ->  elimina un tipo transazione per id */
	@DELETE
	@Path(ApiPaths.DELETE_TIPO + "/{id}")
	ResponseDTO delete(@PathParam("id") Integer id);
}
