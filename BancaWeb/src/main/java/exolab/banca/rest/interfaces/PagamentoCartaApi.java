package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import javax.ws.rs.core.Response;

/**
 * Contratto REST del PAGAMENTO CON CARTA: endpoint ESTERNO (server-to-server),
 * consumato da un sistema terzo (es. la libreria), non dal frontend.
 *
 * URL base: http://localhost:8080/banca/api/pagamentiCarta
 *
 * Sta su una risorsa a se' e non tra i /movimenti perche' cambia il confine di
 * fiducia: il chiamante e' una macchina autenticata per CARTA (non un Utente con
 * emailChiamante). Produce un solo addebito sul conto legato alla carta.
 */
@Path(ApiPaths.PAGAMENTI_CARTA)
@Produces(MediaType.APPLICATION_JSON)
public interface PagamentoCartaApi {

	/**
	 * POST /api/pagamentiCarta/createPagamentoCarta  ->  verifica la carta e addebita
	 * l'importo sul conto ad essa collegato. Una gamba sola (movimento di tipo PAGAMENTO);
	 * l'orchestrazione la fa la testa.
	 */
	@POST
	@Path(ApiPaths.CREATE_PAGAMENTO_CARTA)
	@Consumes(MediaType.APPLICATION_JSON)
	Response createPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO);

	/**
	 * POST /api/pagamentiCarta/confermaPagamentoCarta  ->  FASE 2: verifica l'OTP
	 * (email + codice nel body). 200 se confermato; 403 se codice errato o al 3°
	 * tentativo (rifiutato, con riaccredito); 400 se malformato.
	 */
	@POST
	@Path(ApiPaths.CONFERMA_PAGAMENTO_CARTA)
	@Consumes(MediaType.APPLICATION_JSON)
	Response confermaPagamentoCarta(PagamentoCartaConfermaRequestDTO dto);
}
