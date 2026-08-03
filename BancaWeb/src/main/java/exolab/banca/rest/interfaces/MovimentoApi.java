package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST dei Movimenti.
 *
 * URL base: http://localhost:8080/banca/api/movimenti
 *
 * Scritture: creazione (versamento/pagamento, con aggiornamento del saldo) ed
 * eliminazione con storno del saldo; le orchestra la testa.
 * Letture: lista e dettaglio, per l'ESTRATTO CONTO (erano state rimosse quando non
 * previste dai casi d'uso, sono tornate col frontend). La modifica della causale
 * resta fuori.
 */
@Path(ApiPaths.MOVIMENTI)
@Produces(MediaType.APPLICATION_JSON)
public interface MovimentoApi {

	/**
	 * POST /api/movimenti/getAllMovimenti  ->  ESTRATTO CONTO: l'operatore vede tutti i
	 * movimenti, il cliente solo quelli dei propri conti attivi. POST pur essendo una
	 * lettura: il chiamante viaggia nel BODY, non in query string, per non lasciare
	 * l'email nei log e nella cronologia.
	 */
	@POST
	@Path(ApiPaths.ALL_MOVIMENTI)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getAllMovimenti(ChiamanteRequestDTO richiestaChiamanteDTO);

	/**
	 * POST /api/movimenti/getMovimentoById  ->  dettaglio di un movimento (id nel body).
	 * Riservato all'operatore o al titolare del conto movimentato.
	 */
	@POST
	@Path(ApiPaths.MOVIMENTO_BY_ID)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getMovimentoById(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/createMovimento  ->  crea un movimento e aggiorna il saldo del conto */
	@POST
	@Path(ApiPaths.CREATE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO createMovimento(MovimentoRequestDTO richiestaMovimentoDTO);

	/** POST /api/movimenti/deleteMovimento  ->  elimina un movimento e storna il saldo (id nel body) */
	@POST
	@Path(ApiPaths.DELETE_MOVIMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO deleteMovimento(MovimentoRequestDTO richiestaMovimentoDTO);

	/**
	 * POST /api/movimenti/createPagamento  ->  ENDPOINT UNICO dei pagamenti. Il body e'
	 * il DTO grasso {@link PagamentoRequestDTO}: il suo campo {@code tipo} decide
	 * l'operazione (RICARICA, F24, BOLLETTINO, e gli stub RID/ACCREDITO). Lo smistamento
	 * lo fa la testa; i tipi non ancora implementati tornano 501.
	 */
	@POST
	@Path(ApiPaths.CREATE_PAGAMENTO)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO createPagamento(PagamentoRequestDTO richiestaPagamentoDTO);
}
