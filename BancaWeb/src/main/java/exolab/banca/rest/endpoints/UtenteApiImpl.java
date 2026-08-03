package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.UtenteApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.controller.interfaces.IUtenteController;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint degli Utenti.
 *
 * Come UtenteApiImpl di Libreria: gli endpoint parlano DTO (UtenteRequestDTO in
 * ingresso sulla create, UtenteResponseDTO/lista in uscita) e mappano le
 * il TipoErrore sui codici HTTP: VALIDAZIONE -> 400, NON_TROVATO
 * -> 404, VIOLAZIONE_VINCOLO -> 409, TECNICO -> 500, eccezione
 * imprevista -> 500 generico. Lo statusCode viaggia dentro il ResponseDTO.
 */
public class UtenteApiImpl implements UtenteApi {
	private static final Logger log = LogManager.getLogger(UtenteApiImpl.class);

	@Inject
	private IUtenteController utenteController;

	// disattivazione/riattivazione trascinano anche i CONTI dell'utente: due aggregati,
	// quindi le orchestra la testa (un solo commit). Il resto passa dal tentacolo.
	@Inject
	private ICommonController commonController;

	@Override
	public ResponseDTO login(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo login in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteTrovato = utenteController.login(richiestaUtenteDTO.getEmail(),
					richiestaUtenteDTO.getPassword());
			return CostruttoreRisposta.build(utenteTrovato, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO createUtente(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo createUtente in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteInserito = utenteController.creaUtente(richiestaUtenteDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(utenteInserito, HttpURLConnection.HTTP_CREATED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO updateUtente(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo updateUtente in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteAggiornato = utenteController.aggiornaUtente(richiestaUtenteDTO);
			return CostruttoreRisposta.build(utenteAggiornato, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO disattivaUtente(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo disattivaUtente in UtenteApiImpl, id={}", richiestaUtenteDTO.getId());
		try {
			commonController.disattivaUtente(richiestaUtenteDTO.getId(), richiestaUtenteDTO.getEmailChiamante());
			return CostruttoreRisposta.buildRisposta("Utente disattivato correttamente", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public ResponseDTO riattivaUtente(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo riattivaUtente in UtenteApiImpl, id={}", richiestaUtenteDTO.getId());
		try {
			commonController.riattivaUtente(richiestaUtenteDTO.getId(), richiestaUtenteDTO.getEmailChiamante());
			return CostruttoreRisposta.buildRisposta("Utente riattivato correttamente", HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
