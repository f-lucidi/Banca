package exolab.banca.rest;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei TipoTransazione.
 *
 * URL base: http://localhost:8080/banca/api/tipiTransazione
 *
 * Espone solo la lettura di tutti i tipi (serve a popolare la scelta del tipo in
 * versamento/pagamento). Scritture e lookup per id non sono previsti dai casi
 * d'uso e sono stati rimossi.
 */
@Path(ApiPaths.TIPI_TRANSAZIONE)
@Produces(MediaType.APPLICATION_JSON)
public interface TipoTransazioneApi {

	/** GET /api/tipiTransazione/getAllTipi  ->  tutti i tipi transazione */
	@GET
	@Path(ApiPaths.ALL_TIPI)
	ResponseDTO getAll();
}
