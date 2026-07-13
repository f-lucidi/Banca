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

/**
 * Implementazione dell'endpoint dei TipoTransazione (sola lettura di tutti i tipi).
 *
 * Riceve via @EJB il controller di business e mappa le eccezioni sui codici HTTP:
 * BusinessException -> 500, eccezione imprevista -> 500 generico. Lo statusCode
 * viaggia dentro il ResponseDTO.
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
}
