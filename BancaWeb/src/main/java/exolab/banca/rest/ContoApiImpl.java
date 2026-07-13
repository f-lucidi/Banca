package exolab.banca.rest;

import java.net.HttpURLConnection;
import java.util.List;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ValidazioneException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint dei Conti.
 *
 * Come gli altri ApiImpl: DTO al confine e mapping eccezioni -> HTTP:
 * ValidazioneException -> 400, EntitaNonTrovataException -> 404,
 * ViolazioneVincoloException -> 409, BusinessException -> 500.
 */
public class ContoApiImpl implements ContoApi {
	private static final Logger log = LogManager.getLogger(ContoApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO getAll() {
		log.debug("inizio metodo getAll in ContoApiImpl");
		try {
			List<ContoResponseDTO> contiTrovati = commonController.getAllConti();
			return CostruttoreRisposta.build(contiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getAll in ContoApiImpl");
		}
	}

	@Override
	public ResponseDTO getById(Integer id) {
		log.debug("inizio metodo getById in ContoApiImpl, id={}", id);
		try {
			ContoResponseDTO contoTrovato = commonController.getConto(id);
			return CostruttoreRisposta.build(contoTrovato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// conto inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getById in ContoApiImpl");
		}
	}

	@Override
	public ResponseDTO create(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo create in ContoApiImpl");
		try {
			ContoResponseDTO contoInserito = commonController.creaConto(richiestaContoDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(contoInserito, HttpURLConnection.HTTP_CREATED);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi (iban, campi, utente/carta inesistenti) -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// es. iban duplicato / carta gia' associata ad altro conto -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in ContoApiImpl");
		}
	}

	@Override
	public ResponseDTO update(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo update in ContoApiImpl");
		try {
			ContoResponseDTO contoAggiornato = commonController.aggiornaConto(richiestaContoDTO);
			return CostruttoreRisposta.build(contoAggiornato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// conto inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// es. iban duplicato / carta gia' associata -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo update in ContoApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(Integer id) {
		log.debug("inizio metodo delete in ContoApiImpl, id={}", id);
		try {
			commonController.eliminaConto(id);
			return CostruttoreRisposta.buildMessaggio("Conto eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// conto inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// conto ancora referenziato (FK da movimento) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in ContoApiImpl");
		}
	}
}
