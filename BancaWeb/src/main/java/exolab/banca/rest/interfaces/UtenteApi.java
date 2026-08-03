package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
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

	/*
	 * getAllUtenti NON c'e' piu': l'elenco utenti lo serve getDashboard, che oltre a
	 * filtrarlo per ruolo porta anche il conteggio dei conti. Tenere qui un secondo
	 * endpoint che ritornava TUTTI gli utenti senza limiti, non chiamato da nessuno,
	 * era superficie esposta senza contropartita.
	 */

	/** POST /api/utenti/login  ->  verifica email+password, ritorna l'utente (con ruolo) */
	@POST
	@Path(ApiPaths.LOGIN)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO login(UtenteRequestDTO richiestaUtenteDTO);

	/** POST /api/utenti/createUtente  ->  crea un nuovo utente (UtenteRequestDTO nel body, senza id) */
	@POST
	@Path(ApiPaths.CREATE_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO createUtente(UtenteRequestDTO richiestaUtenteDTO);

	/**
	 * POST /api/utenti/updateUtente  ->  aggiorna un utente (UtenteRequestDTO con id nel body).
	 * Lo usa sia l'operatore sia il cliente sul PROPRIO profilo.
	 * NB: il campo ruolo resta modificabile via questo endpoint -> un cliente potrebbe
	 * auto-promuoversi. Andrebbe separato (updateProfilo che ignora il ruolo) o controllato.
	 */
	@POST
	@Path(ApiPaths.UPDATE_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO updateUtente(UtenteRequestDTO richiestaUtenteDTO);

	/**
	 * POST /api/utenti/disattivaUtente  ->  DISATTIVA un utente per id (id nel body) e, a
	 * cascata, tutti i suoi conti. Non cancella nessuna riga: e' un update, e il nome lo
	 * dice.
	 */
	@POST
	@Path(ApiPaths.DISATTIVA_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO disattivaUtente(UtenteRequestDTO richiestaUtenteDTO);

	/**
	 * POST /api/utenti/riattivaUtente  ->  RIATTIVA un utente per id (id nel body) e i
	 * suoi conti. Riservato all'operatore: e' la via d'uscita da una disattivazione.
	 */
	@POST
	@Path(ApiPaths.RIATTIVA_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO riattivaUtente(UtenteRequestDTO richiestaUtenteDTO);
}
