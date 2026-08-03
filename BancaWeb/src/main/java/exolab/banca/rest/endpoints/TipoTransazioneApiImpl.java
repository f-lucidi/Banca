package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.TipoTransazioneApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ITipoTransazioneController;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei TipoTransazione (sola lettura di tutti i tipi).
 *
 * Riceve via @Inject il controller di business e mappa le eccezioni sui codici HTTP:
 * BusinessException -> 500, eccezione imprevista -> 500 generico. Lo statusCode
 * viaggia dentro il ResponseDTO.
 */
public class TipoTransazioneApiImpl implements TipoTransazioneApi {
	private static final Logger log = LogManager.getLogger(TipoTransazioneApiImpl.class);

	@Inject
	private ITipoTransazioneController tipoTransazioneController;

	@Override
	public ResponseDTO getAllTipiTransazione(ChiamanteRequestDTO richiestaChiamanteDTO) {
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getAllTipiTransazione in TipoTransazioneApiImpl, emailChiamante={}", emailChiamante);
		try {
			List<TipoTransazione> tipiTrovati = tipoTransazioneController.getAllTipiTransazione(emailChiamante);
			return CostruttoreRisposta.build(tipiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
