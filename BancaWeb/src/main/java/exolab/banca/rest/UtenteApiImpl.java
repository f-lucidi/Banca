package exolab.banca.rest;

import java.net.HttpURLConnection;
import java.util.List;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.CredenzialiNonValideException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ValidazioneException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint degli Utenti.
 *
 * Come UtenteApiImpl di Libreria: gli endpoint parlano DTO (UtenteRequestDTO in
 * ingresso sulla create, UtenteResponseDTO/lista in uscita) e mappano le
 * eccezioni sui codici HTTP: ValidazioneException -> 400, EntitaNonTrovataException
 * -> 404, ViolazioneVincoloException -> 409, BusinessException -> 500, eccezione
 * imprevista -> 500 generico. Lo statusCode viaggia dentro il ResponseDTO.
 */
public class UtenteApiImpl implements UtenteApi {
	private static final Logger log = LogManager.getLogger(UtenteApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO getAll() {
		log.debug("inizio metodo getAll in UtenteApiImpl");
		try {
			List<UtenteResponseDTO> utentiTrovati = commonController.getAllUtenti();
			return CostruttoreRisposta.build(utentiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getAll in UtenteApiImpl");
		}
	}

	@Override
	public ResponseDTO login(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo login in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteTrovato = commonController.login(richiestaUtenteDTO.getEmail(),
					richiestaUtenteDTO.getPassword());
			return CostruttoreRisposta.build(utenteTrovato, HttpURLConnection.HTTP_OK);
		} catch (CredenzialiNonValideException eccezione) {
			// email inesistente o password errata (non distinti) -> 401 Unauthorized
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_UNAUTHORIZED);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo login in UtenteApiImpl");
		}
	}

	@Override
	public ResponseDTO getById(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo getById in UtenteApiImpl, id={}", richiestaUtenteDTO.getId());
		try {
			UtenteResponseDTO utenteTrovato = commonController.getUtente(richiestaUtenteDTO.getId());
			return CostruttoreRisposta.build(utenteTrovato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// utente inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getById in UtenteApiImpl");
		}
	}

	@Override
	public ResponseDTO create(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo create in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteInserito = commonController.creaUtente(richiestaUtenteDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(utenteInserito, HttpURLConnection.HTTP_CREATED);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// es. ID_RUOLO inesistente/nullo -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in UtenteApiImpl");
		}
	}

	@Override
	public ResponseDTO update(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo update in UtenteApiImpl");
		try {
			UtenteResponseDTO utenteAggiornato = commonController.aggiornaUtente(richiestaUtenteDTO);
			return CostruttoreRisposta.build(utenteAggiornato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// utente inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// es. email/cf duplicati -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo update in UtenteApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(UtenteRequestDTO richiestaUtenteDTO) {
		log.debug("inizio metodo delete in UtenteApiImpl, id={}", richiestaUtenteDTO.getId());
		try {
			commonController.eliminaUtente(richiestaUtenteDTO.getId());
			return CostruttoreRisposta.buildMessaggio("Utente eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// utente inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// utente ancora referenziato (FK) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in UtenteApiImpl");
		}
	}
}
