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
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei Movimenti (estratto conto + creazione +
 * eliminazione con storno).
 *
 * Come UtenteApiImpl: gli endpoint parlano DTO e mappano il TipoErrore sui codici
 * HTTP: VALIDAZIONE -> 400, NON_TROVATO -> 404,
 * SALDO_INSUFFICIENTE / VIOLAZIONE_VINCOLO -> 409, TECNICO
 * -> 500, eccezione imprevista -> 500 generico. Lo statusCode viaggia nel ResponseDTO.
 */
public class MovimentoApiImpl implements MovimentoApi {
	private static final Logger log = LogManager.getLogger(MovimentoApiImpl.class);

	// le SCRITTURE toccano movimento E saldo del conto: due aggregati, le orchestra la testa
	@Inject
	private ICommonController commonController;

	// le LETTURE (estratto conto) riguardano il solo movimento: tentacolo autonomo
	@Inject
	private IMovimentoController movimentoController;

	@Override
	public ResponseDTO getAllMovimenti(ChiamanteRequestDTO richiestaChiamanteDTO) {
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getAllMovimenti in MovimentoApiImpl, emailChiamante={}", emailChiamante);
		try {
			List<MovimentoResponseDTO> movimentiTrovati = movimentoController.getAllMovimenti(emailChiamante);
			return CostruttoreRisposta.build(movimentiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO getMovimentoById(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo getMovimentoById in MovimentoApiImpl, id={}", richiestaMovimentoDTO.getId());
		try {
			MovimentoResponseDTO movimentoTrovato = movimentoController
					.getMovimentoById(richiestaMovimentoDTO.getId(), richiestaMovimentoDTO.getEmailChiamante());
			return CostruttoreRisposta.build(movimentoTrovato, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO createMovimento(MovimentoRequestDTO richiestaMovimentoDTO) {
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
	public ResponseDTO createPagamento(PagamentoRequestDTO richiestaPagamentoDTO) {
		// ENDPOINT UNICO: il tipo dentro il DTO decide l'operazione, lo smista la testa.
		// Qui l'adapter e' sottile come sempre: delega e mappa il TipoErrore sullo status
		// (i tipi non ancora implementati arrivano come NON_IMPLEMENTATO -> 501).
		log.debug("inizio metodo createPagamento in MovimentoApiImpl, tipo={}", richiestaPagamentoDTO.getTipo());
		try {
			MovimentoResponseDTO movimento = commonController.eseguiPagamento(richiestaPagamentoDTO);
			return CostruttoreRisposta.build(movimento, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO deleteMovimento(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo deleteMovimento in MovimentoApiImpl, id={}", richiestaMovimentoDTO.getId());
		try {
			commonController.eliminaMovimento(richiestaMovimentoDTO.getId(), richiestaMovimentoDTO.getEmailChiamante());
			return CostruttoreRisposta.buildRisposta("Movimento eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
