package exolab.banca.rest;

import java.net.HttpURLConnection;
import java.util.List;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.model.TipoTransazione;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint dei TipoTransazione.
 *
 * Riceve via @EJB il controller di business e mappa le eccezioni sui codici HTTP:
 * EntitaNonTrovataException -> 404, ViolazioneVincoloException -> 409,
 * BusinessException -> 500. Lo statusCode viaggia dentro il ResponseDTO.
 */
public class TipoTransazioneApiImpl implements TipoTransazioneApi {
	private static final Logger log = LogManager.getLogger(TipoTransazioneApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO getAll() {
		log.debug("inizio metodo getAll in TipoTransazioneApiImpl");
		try {
			List<TipoTransazione> tipiTrovati = commonController.getAllTipiTransazione();
			return CostruttoreRisposta.build(tipiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getAll in TipoTransazioneApiImpl");
		}
	}

	@Override
	public ResponseDTO getById(Integer id) {
		log.debug("inizio metodo getById in TipoTransazioneApiImpl, id={}", id);
		try {
			TipoTransazione tipoTrovato = commonController.getTipoTransazione(id);
			return CostruttoreRisposta.build(tipoTrovato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// tipo transazione inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getById in TipoTransazioneApiImpl");
		}
	}

	@Override
	public ResponseDTO create(TipoTransazione tipoTransazione) {
		log.debug("inizio metodo create in TipoTransazioneApiImpl");
		try {
			TipoTransazione tipoInserito = commonController.creaTipoTransazione(tipoTransazione);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(tipoInserito, HttpURLConnection.HTTP_CREATED);
		} catch (ViolazioneVincoloException eccezione) {
			// es. descrizione duplicata / vincolo violato -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in TipoTransazioneApiImpl");
		}
	}

	@Override
	public ResponseDTO update(TipoTransazione tipoTransazione) {
		log.debug("inizio metodo update in TipoTransazioneApiImpl");
		try {
			TipoTransazione tipoAggiornato = commonController.aggiornaTipoTransazione(tipoTransazione);
			return CostruttoreRisposta.build(tipoAggiornato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// tipo transazione inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// descrizione duplicata -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo update in TipoTransazioneApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(Integer id) {
		log.debug("inizio metodo delete in TipoTransazioneApiImpl, id={}", id);
		try {
			commonController.eliminaTipoTransazione(id);
			return CostruttoreRisposta.buildMessaggio("Tipo transazione eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// tipo transazione inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// tipo ancora referenziato da un movimento (FK) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in TipoTransazioneApiImpl");
		}
	}
}
