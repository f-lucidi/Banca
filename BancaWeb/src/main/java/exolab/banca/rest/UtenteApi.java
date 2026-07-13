package exolab.banca.rest;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;

/**
 * Contratto REST degli Utenti.
 *
 * URL base: http://localhost:8080/banca/api/utenti
 */
@Path(ApiPaths.UTENTI)
@Produces(MediaType.APPLICATION_JSON)
public interface UtenteApi {

	/** GET /api/utenti/getAllUtenti  ->  tutti gli utenti */
	@GET
	@Path(ApiPaths.ALL_UTENTI)
	ResponseDTO getAll();

	/** POST /api/utenti/login  ->  verifica email+password, ritorna l'utente (con ruolo) */
	@POST
	@Path(ApiPaths.LOGIN)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO login(UtenteRequestDTO richiestaUtenteDTO);

	/** POST /api/utenti/getUtenteById  ->  un utente per id (id nel body) */
	@POST
	@Path(ApiPaths.UTENTE_BY_ID)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getById(UtenteRequestDTO richiestaUtenteDTO);

	/** POST /api/utenti/createUtente  ->  crea un nuovo utente (UtenteRequestDTO nel body, senza id) */
	@POST
	@Path(ApiPaths.CREATE_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(UtenteRequestDTO richiestaUtenteDTO);

	/** POST /api/utenti/updateUtente  ->  aggiorna un utente (UtenteRequestDTO con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO update(UtenteRequestDTO richiestaUtenteDTO);

	/** POST /api/utenti/deleteUtente  ->  elimina un utente per id (id nel body) */
	@POST
	@Path(ApiPaths.DELETE_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO delete(UtenteRequestDTO richiestaUtenteDTO);
}
