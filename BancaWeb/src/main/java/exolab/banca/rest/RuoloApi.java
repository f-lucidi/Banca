package exolab.banca.rest;

import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Ruoli.
 *
 * URL base: http://localhost:8080/banca/api/ruoli
 *
 * Espone solo la lettura di tutti i ruoli (serve a popolare la tendina ruolo in
 * fase di registrazione utente). Scritture e lookup per id non sono previsti dai
 * casi d'uso e sono stati rimossi.
 */
@Path(ApiPaths.RUOLI)
@Produces(MediaType.APPLICATION_JSON)
public interface RuoloApi {

	/** GET /api/ruoli/getAllRuoli  ->  tutti i ruoli */
	@GET
	@Path(ApiPaths.ALL_RUOLI)
	ResponseDTO getAll();
}
