package exolab.banca.rest;

import java.net.HttpURLConnection;
import java.util.List;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CartaResponseDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ValidazioneException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint delle Carte.
 *
 * Come CartaApiImpl di Utente: gli endpoint parlano DTO (CartaRequestDTO in
 * ingresso sulla create, CartaResponseDTO/lista in uscita) e mappano le eccezioni
 * sui codici HTTP: ValidazioneException -> 400, EntitaNonTrovataException -> 404,
 * ViolazioneVincoloException -> 409, BusinessException -> 500, eccezione imprevista
 * -> 500 generico. Lo statusCode viaggia dentro il ResponseDTO.
 */
public class CartaApiImpl implements CartaApi {
	private static final Logger log = LogManager.getLogger(CartaApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO getAll() {
		log.debug("inizio metodo getAll in CartaApiImpl");
		try {
			List<CartaResponseDTO> carteTrovate = commonController.getAllCarte();
			return CostruttoreRisposta.build(carteTrovate, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getAll in CartaApiImpl");
		}
	}

	@Override
	public ResponseDTO getById(Integer id) {
		log.debug("inizio metodo getById in CartaApiImpl, id={}", id);
		try {
			CartaResponseDTO cartaTrovata = commonController.getCarta(id);
			return CostruttoreRisposta.build(cartaTrovata, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// carta inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo getById in CartaApiImpl");
		}
	}

	@Override
	public ResponseDTO create(CartaRequestDTO richiestaCartaDTO) {
		log.debug("inizio metodo create in CartaApiImpl");
		try {
			CartaResponseDTO cartaInserita = commonController.creaCarta(richiestaCartaDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(cartaInserita, HttpURLConnection.HTTP_CREATED);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi (formato numero/pin/cvv, campo mancante) -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// es. numero carta duplicato -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in CartaApiImpl");
		}
	}

	@Override
	public ResponseDTO update(CartaRequestDTO richiestaCartaDTO) {
		log.debug("inizio metodo update in CartaApiImpl");
		try {
			CartaResponseDTO cartaAggiornata = commonController.aggiornaCarta(richiestaCartaDTO);
			return CostruttoreRisposta.build(cartaAggiornata, HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// carta inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (ViolazioneVincoloException eccezione) {
			// numero carta duplicato -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo update in CartaApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(Integer id) {
		log.debug("inizio metodo delete in CartaApiImpl, id={}", id);
		try {
			commonController.eliminaCarta(id);
			return CostruttoreRisposta.buildMessaggio("Carta eliminata correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// carta inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (ViolazioneVincoloException eccezione) {
			// carta ancora referenziata (FK da conto) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in CartaApiImpl");
		}
	}
}
