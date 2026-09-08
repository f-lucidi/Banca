package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.MovimentoApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.controller.interfaces.IMovimentoController;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.MovimentoRigaResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei Movimenti (estratto conto + creazione +
 * eliminazione con storno).
 *
 * Come UtenteApiImpl: gli endpoint parlano DTO e mappano il TipoErrore sui
 * codici HTTP: VALIDAZIONE -> 400, NON_TROVATO -> 404, SALDO_INSUFFICIENTE /
 * VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500, eccezione imprevista -> 500
 * generico. Lo statusCode viaggia nel ResponseDTO.
 */
public class MovimentoApiImpl implements MovimentoApi {
	private static final Logger log = LogManager.getLogger(MovimentoApiImpl.class);

	// le SCRITTURE toccano movimento E saldo del conto: due aggregati, le orchestra
	// la testa
	@Inject
	private ICommonController commonController;

	// le LETTURE (estratto conto) riguardano il solo movimento: tentacolo autonomo
	@Inject
	private IMovimentoController movimentoController;

	@Override
	public Response getAllMovimenti(ChiamanteRequestDTO richiestaChiamanteDTO) {
		String codiceAccount = richiestaChiamanteDTO.getCodiceAccount();
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getAllMovimenti in MovimentoApiImpl, codiceAccount={}", codiceAccount);
		try {
			List<MovimentoRigaResponseDTO> movimentiTrovati = movimentoController.getAllMovimenti(codiceAccount,
					emailChiamante);
			return CostruttoreRisposta.build(movimentiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public Response getMovimentoById(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo getMovimentoById in MovimentoApiImpl, id={}", richiestaMovimentoDTO.getId());
		try {
			MovimentoResponseDTO movimentoTrovato = movimentoController.getMovimentoById(richiestaMovimentoDTO.getId(),
					richiestaMovimentoDTO.getCodiceAccount(), richiestaMovimentoDTO.getEmailChiamante());
			return CostruttoreRisposta.build(movimentoTrovato, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public Response createMovimento(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo createMovimento in MovimentoApiImpl");
		try {
			MovimentoResponseDTO movimentoInserito = commonController.creaMovimento(richiestaMovimentoDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(movimentoInserito, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public Response createPagamento(PagamentoRequestDTO richiestaPagamentoDTO) {
		// ENDPOINT UNICO: il tipo dentro il DTO decide l'operazione, lo smista la
		// testa.
		// Qui l'adapter e' sottile come sempre: delega e mappa il TipoErrore sullo
		// status
		// (i tipi non ancora implementati arrivano come NON_IMPLEMENTATO -> 501).
		log.debug("inizio metodo createPagamento in MovimentoApiImpl, tipo={}", richiestaPagamentoDTO.getTipo());
		try {
			// Object: bonifico/ricarica/F24 tornano un MovimentoResponseDTO,
			// RID_SOTTOSCRIZIONE torna null (FASE 1: apre la prima rata + OTP, il RUM
			// arriva alla conferma su /confermaPagamentoCarta), RID_ADDEBITO un
			// AddebitoResponseDTO (esito). Finiscono tutti in ResponseDTO.data (Object).
			Object risultato = commonController.eseguiPagamento(richiestaPagamentoDTO);
			return CostruttoreRisposta.build(risultato, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

}
