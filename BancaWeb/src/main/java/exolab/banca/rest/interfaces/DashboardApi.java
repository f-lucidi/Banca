package exolab.banca.rest.interfaces;

import javax.ws.rs.Consumes;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;

import exolab.banca.utility.constants.ApiPaths;
import exolab.banca.utility.constants.PaginazioneCostanti;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;

/**
 * Contratto REST della Dashboard.
 *
 * URL base: http://localhost:8080/banca/api/dashboard
 *
 * Due letture, entrambe tagliate su quella vista. getDashboard e' l'unico endpoint che
 * il frontend chiama al MOUNT; getContiByUtente e' il suo seguito, chiamato solo
 * quando l'operatore espande una riga. Non sono risorse a DB: sono le due schermate
 * della dashboard, ed e' per questo che stanno insieme qui invece che sotto /conti.
 */
@Path(ApiPaths.DASHBOARD)
@Produces(MediaType.APPLICATION_JSON)
public interface DashboardApi {

	/**
	 * POST /api/dashboard/getDashboard?offset=0&amp;limit=20  ->  tutto cio' che serve
	 * alla dashboard al mount, con contenuto deciso dal RUOLO del chiamante:
	 * all'operatore una PAGINA di utenti col conteggio dei loro conti piu' il totale,
	 * al cliente i suoi conti e i tipi transazione.
	 *
	 * POST pur essendo una lettura: il chiamante viaggia nel BODY, per non lasciare
	 * l'email negli access log. offset e limit invece stanno in query string - non sono
	 * dati personali, e nel body sarebbero comunque finiti.
	 *
	 * I due &#64;DefaultValue non sono un dettaglio: senza, una chiamata priva di query
	 * string arriverebbe con due null e finirebbe in un 400. Cosi' invece "nessun
	 * parametro" significa prima pagina, e chi non pagina non deve sapere che esiste
	 * una paginazione.
	 *
	 * offset e limit valgono solo per l'operatore: al cliente i conti arrivano tutti.
	 */
	@POST
	@Path(ApiPaths.GET_DASHBOARD)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getDashboard(
			@QueryParam("offset") @DefaultValue(PaginazioneCostanti.OFFSET_DEFAULT) Integer offset,
			@QueryParam("limit") @DefaultValue(PaginazioneCostanti.LIMITE_DEFAULT) Integer limite,
			ChiamanteRequestDTO richiestaChiamanteDTO);

	/**
	 * POST /api/dashboard/getContiByUtente  ->  i conti di UN utente, chiusi compresi.
	 * Riservato all'operatore: al cliente i propri conti arrivano gia' con getDashboard.
	 *
	 * E' cio' che permette alla dashboard di non caricare nessun conto al mount: della
	 * riga utente basta il conteggio, e questi si chiedono all'espansione.
	 *
	 * Riusa ContoRequestDTO come body invece di un DTO dedicato: servono idUtente ed
	 * emailChiamante, che ci sono gia'; gli altri campi restano null.
	 */
	@POST
	@Path(ApiPaths.CONTI_BY_UTENTE)
	@Consumes(MediaType.APPLICATION_JSON)
	ResponseDTO getContiByUtente(ContoRequestDTO richiestaContoDTO);
}
