package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.PagamentoCartaApi;

import java.net.HttpURLConnection;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint ESTERNO di pagamento con carta.
 *
 * Adapter sottile come gli altri ApiImpl: delega alla testa e mappa il TipoErrore
 * sui codici HTTP (VALIDAZIONE -> 400, VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500,
 * eccezione imprevista -> 500 generico). Lo statusCode viaggia nel ResponseDTO.
 */
public class PagamentoCartaApiImpl implements PagamentoCartaApi {
	private static final Logger log = LogManager.getLogger(PagamentoCartaApiImpl.class);

	/**
	 * Esito OPACO verso il consumer esterno: qualunque sia la natura del rifiuto
	 * (carta non valida, conto assente/disattivato, fondi insufficienti, guasto
	 * tecnico) il client riceve SEMPRE questo messaggio. E' un endpoint server-to-server
	 * per un terzo: dirgli PERCHE' e' fallito lo farebbe da oracolo (chi indovina un
	 * numero carta capirebbe dal messaggio se esiste, se ha saldo, ...). Il motivo vero
	 * resta DOVE serve - nei log - inciso dalle *Validation e dalla testa; qui, al
	 * confine, si tiene solo l'esito.
	 */
	private static final String MESSAGGIO_RIFIUTO = "TRANSAZIONE RIFIUTATA";

	// verifica carta + addebito sul conto: cross-aggregato, lo orchestra la testa
	@Inject
	private ICommonController commonController;

	@Override
	public Response createPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO) {
		log.debug("inizio metodo createPagamentoCarta in PagamentoCartaApiImpl");
		try {
			PagamentoCartaResponseDTO movimento = commonController.iniziaPagamentoCarta(richiestaPagamentoCartaDTO);
			// 201 Created: l'addebito e' un movimento nuovo
			return CostruttoreRisposta.build(movimento, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			// il PERCHE' vero lo logga gia' la testa; qui si annota l'esito al confine e
			// si risponde OPACO. Lo status di un rifiuto di business e' SEMPRE 400, a
			// prescindere dalla natura (VALIDAZIONE, VIOLAZIONE_VINCOLO, ...): anche il
			// codice HTTP, come il messaggio, non deve far da oracolo al consumer. Il 500
			// resta al solo guasto tecnico (sotto), cosi' il terzo distingue "riprova".
			log.warn("createPagamentoCarta rifiutato ({}): {}", eccezione.getTipo(), eccezione.getMessage());
			return CostruttoreRisposta.buildRisposta(MESSAGGIO_RIFIUTO, HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (Exception eccezione) {
			log.error("errore inatteso in createPagamentoCarta", eccezione);
			return CostruttoreRisposta.buildRisposta(MESSAGGIO_RIFIUTO, HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public Response confermaPagamentoCarta(PagamentoCartaConfermaRequestDTO dto) {
		log.debug("inizio metodo confermaPagamentoCarta in PagamentoCartaApiImpl");
		try {
			commonController.confermaPagamentoCarta(dto);
			return CostruttoreRisposta.buildRisposta("Pagamento confermato", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			// A DIFFERENZA di createPagamentoCarta, qui lo status e' quello REALE del tipo
			// (403 su OTP errato/rifiutato): deroga consapevole all'opacita', la libreria
			// DEVE sapere se il codice e' sbagliato per far riprovare il titolare.
			log.warn("confermaPagamentoCarta ({}): {}", eccezione.getTipo(), eccezione.getMessage());
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			log.error("errore inatteso in confermaPagamentoCarta", eccezione);
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
