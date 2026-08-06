package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.CartaRequestDTO;
import javax.ws.rs.core.Response;

/**
 * Contratto REST delle Carte.
 *
 * URL base: http://localhost:8080/banca/api/carte
 */
@Path(ApiPaths.CARTE)
@Produces(MediaType.APPLICATION_JSON)
public interface CartaApi {

	/** POST /api/carte/creaCarta  ->  crea una carta e la associa al conto (CartaRequestDTO nel body) */
	@POST
	@Path(ApiPaths.CREA_CARTA)
	@Consumes(MediaType.APPLICATION_JSON)
	Response creaCarta(CartaRequestDTO richiestaCartaDTO);
}
