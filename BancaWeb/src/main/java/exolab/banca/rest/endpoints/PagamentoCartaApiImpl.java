package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.PagamentoCartaApi;

import java.net.HttpURLConnection;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Implementazione dell'endpoint ESTERNO di pagamento con carta.
 *
 * Adapter sottile: delega alla testa e mappa il TipoErrore sui codici HTTP. Il lock
 * col batch scheduler NON e' qui: lo prende la testa, al confine transazionale (READ
 * lock nei metodi che aprono begin()). Se il batch e' in corso, la testa lancia
 * BusinessException(SERVIZIO_NON_DISPONIBILE) -> qui diventa 503.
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
			// "sistema in elaborazione" (batch scheduler in corso) NON e' un rifiuto: 503
			// esplicito, cosi' il chiamante ritenta. Deroga consapevole all'opacita'.
			if (TipoErrore.SERVIZIO_NON_DISPONIBILE == eccezione.getTipo()) {
				log.warn("createPagamentoCarta respinto: sistema in elaborazione (batch scheduler)");
				return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), HttpURLConnection.HTTP_UNAVAILABLE);
			}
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
	public Response confermaPagamentoCarta(PagamentoCartaConfermaRequestDTO richiestaConfermaPagamento) {
		log.debug("inizio metodo confermaPagamentoCarta in PagamentoCartaApiImpl");
		try {
			MandatoResponseDTO esitoSottoscrizione = commonController.confermaPagamentoCarta(richiestaConfermaPagamento);
			// prima rata di una sottoscrizione RID: la conferma dell'OTP ha creato il mandato,
			// rispondo 201 + il RUM. Un pagamento carta normale torna null -> 200.
			if (null != esitoSottoscrizione) {
				return CostruttoreRisposta.build(esitoSottoscrizione, HttpURLConnection.HTTP_CREATED);
			}
			return CostruttoreRisposta.buildRisposta("Pagamento confermato", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			// Lo status e' quello REALE del tipo (403 su OTP errato, 412 se non c'e' pending,
			// 503 se il batch e' in corso): la libreria DEVE distinguere i casi.
			log.warn("confermaPagamentoCarta ({}): {}", eccezione.getTipo(), eccezione.getMessage());
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			log.error("errore inatteso in confermaPagamentoCarta", eccezione);
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
