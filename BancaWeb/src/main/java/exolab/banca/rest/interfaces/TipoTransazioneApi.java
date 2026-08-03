package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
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

	/**
	 * POST /api/tipiTransazione/getAllTipi  ->  tutti i tipi (serve alla dashboard cliente).
	 * POST pur essendo una lettura: il chiamante viaggia nel BODY, non in query string,
	 * per non lasciare l'email nei log e nella cronologia.
	 */
	@POST
	@Path(ApiPaths.ALL_TIPI)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getAllTipiTransazione(ChiamanteRequestDTO richiestaChiamanteDTO);
}
