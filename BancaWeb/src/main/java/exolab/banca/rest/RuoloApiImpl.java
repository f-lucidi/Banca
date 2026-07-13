package exolab.banca.rest;

import java.net.HttpURLConnection;
import java.util.List;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.model.Ruolo;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint dei Ruoli.
 *
 * Riceve via @EJB il controller di business e mappa le eccezioni sui codici HTTP
 * come in Libreria: EntitaNonTrovataException -> 404, ViolazioneVincoloException
 * -> 409, BusinessException -> 500, eccezione imprevista -> 500 generico. Lo
 * statusCode viaggia dentro il ResponseDTO.
 */
public class RuoloApiImpl implements RuoloApi {
	private static final Logger log = LogManager.getLogger(RuoloApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO getAll() {
		log.debug("inizio metodo getAll in RuoloApiImpl");
		try {
			List<Ruolo> ruoliTrovati = commonController.getAllRuoli();
			return CostruttoreRisposta.build(ruoliTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getAll in RuoloApiImpl");
		}
	}

	@Override
	public ResponseDTO getById(Integer id) {
		log.debug("inizio metodo getById in RuoloApiImpl, id={}", id);
		try {
			Ruolo ruoloTrovato = commonController.getRuolo(id);
			return CostruttoreRisposta.build(ruoloTrovato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// ruolo inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getById in RuoloApiImpl");
		}
	}

	@Override
	public ResponseDTO create(Ruolo ruolo) {
		log.debug("inizio metodo create in RuoloApiImpl");
		try {
			Ruolo ruoloInserito = commonController.creaRuolo(ruolo);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(ruoloInserito, HttpURLConnection.HTTP_CREATED);
		} catch (ViolazioneVincoloException eccezione) {
			// es. descrizione duplicata / vincolo violato -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in RuoloApiImpl");
		}
	}

	@Override
	public ResponseDTO update(Ruolo ruolo) {
		log.debug("inizio metodo update in RuoloApiImpl");
		try {
			Ruolo ruoloAggiornato = commonController.aggiornaRuolo(ruolo);
			return CostruttoreRisposta.build(ruoloAggiornato, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// ruolo inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// descrizione duplicata -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo update in RuoloApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(Integer id) {
		log.debug("inizio metodo delete in RuoloApiImpl, id={}", id);
		try {
			commonController.eliminaRuolo(id);
			return CostruttoreRisposta.buildMessaggio("Ruolo eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// ruolo inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// ruolo ancora referenziato (es. da un utente) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in RuoloApiImpl");
		}
	}
}
