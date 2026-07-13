package exolab.banca.rest;

import javax.ws.rs.Consumes;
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
 * Restano solo le due operazioni previste dai casi d'uso: creazione (versamento/
 * pagamento, con aggiornamento del saldo) ed eliminazione con storno del saldo.
 * Lettura lista/per-id e modifica causale non sono previste e sono state rimosse.
 */
@Path(ApiPaths.MOVIMENTI)
@Produces(MediaType.APPLICATION_JSON)
public interface MovimentoApi {

	/** POST /api/movimenti/createMovimento  ->  crea un movimento e aggiorna il saldo del conto */
	@POST
	@Path(ApiPaths.CREATE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO create(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/deleteMovimento  ->  elimina un movimento e storna il saldo (id nel body) */
	@POST
	@Path(ApiPaths.DELETE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO delete(MovimentoRequestDTO richiestaMovimentoDTO);
}
