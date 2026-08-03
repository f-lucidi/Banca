package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Conti.
 *
 * URL base: http://localhost:8080/banca/api/conti
 */
@Path(ApiPaths.CONTI)
@Produces(MediaType.APPLICATION_JSON)
public interface ContoApi {

	/**
	 * GET /api/conti/getAllConti?emailChiamante=...  ->  i conti che il chiamante puo'
	 * vedere: TUTTI se operatore, solo i propri se cliente (lo decide il backend).
	 * Niente body su una GET: il chiamante viaggia come query param.
	 */
	@POST
	@Path(ApiPaths.ALL_CONTI)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getAllConti(ChiamanteRequestDTO richiestaChiamanteDTO);

	/** POST /api/conti/createConto  ->  crea un nuovo conto (ContoRequestDTO nel body, senza id/saldo) */
	@POST
	@Path(ApiPaths.CREATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO createConto(ContoRequestDTO richiestaContoDTO);

	/** POST /api/conti/updateConto  ->  aggiorna un conto (ContoRequestDTO con id nel body) */
	@POST
	@Path(ApiPaths.UPDATE_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO updateConto(ContoRequestDTO richiestaContoDTO);

	/**
	 * POST /api/conti/disattivaConto  ->  DISATTIVA un conto per id (solo operatore).
	 * Non cancella la riga: la porta allo stato 2, quindi e' un update e non una DELETE.
	 * Id e chiamante nel body, come le altre scritture.
	 */
	@POST
	@Path(ApiPaths.DISATTIVA_CONTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO disattivaConto(ContoRequestDTO richiestaContoDTO);
}
