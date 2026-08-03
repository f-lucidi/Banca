package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.RuoloApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.IRuoloController;
import exolab.banca.model.Ruolo;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint dei Ruoli (sola lettura di tutti i ruoli).
 *
 * Riceve via @Inject il controller di business e mappa le eccezioni sui codici HTTP:
 * BusinessException -> 500, eccezione imprevista -> 500 generico. Lo statusCode
 * viaggia dentro il ResponseDTO.
 */
public class RuoloApiImpl implements RuoloApi {
	private static final Logger log = LogManager.getLogger(RuoloApiImpl.class);

	@Inject
	private IRuoloController ruoloController;

	@Override
	public ResponseDTO getAllRuoli(ChiamanteRequestDTO richiestaChiamanteDTO) {
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getAllRuoli in RuoloApiImpl, emailChiamante={}", emailChiamante);
		try {
			List<Ruolo> ruoliTrovati = ruoloController.getAllRuoli(emailChiamante);
			return CostruttoreRisposta.build(ruoliTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
