package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.ContoApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.IContoController;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei Conti.
 *
 * Come gli altri ApiImpl: DTO al confine e mapping TipoErrore -> HTTP, letto dalla
 * BusinessException catturata: VALIDAZIONE -> 400, NON_TROVATO -> 404,
 * VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500.
 */
public class ContoApiImpl implements ContoApi {
	private static final Logger log = LogManager.getLogger(ContoApiImpl.class);

	@Inject
	private IContoController contoController;

	@Override
	public ResponseDTO getAllConti(ChiamanteRequestDTO richiestaChiamanteDTO) {
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getAllConti in ContoApiImpl, emailChiamante={}", emailChiamante);
		try {
			List<ContoResponseDTO> contiTrovati = contoController.getAllConti(emailChiamante);
			return CostruttoreRisposta.build(contiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO createConto(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo createConto in ContoApiImpl");
		try {
			ContoResponseDTO contoInserito = contoController.creaConto(richiestaContoDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(contoInserito, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO updateConto(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo updateConto in ContoApiImpl");
		try {
			ContoResponseDTO contoAggiornato = contoController.aggiornaConto(richiestaContoDTO);
			return CostruttoreRisposta.build(contoAggiornato, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO disattivaConto(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo disattivaConto in ContoApiImpl, id={}", richiestaContoDTO.getId());
		try {
			contoController.disattivaConto(richiestaContoDTO.getId(), richiestaContoDTO.getEmailChiamante());
			return CostruttoreRisposta.buildRisposta("Conto disattivato correttamente", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
