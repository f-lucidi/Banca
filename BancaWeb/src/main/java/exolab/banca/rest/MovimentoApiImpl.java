package exolab.banca.rest;

import java.net.HttpURLConnection;

import javax.ejb.EJB;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.CommonController;
import exolab.banca.rest.endpoints.CostruttoreRisposta;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.ResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.SaldoInsufficienteException;
import exolab.banca.utility.errors.ValidazioneException;
import exolab.banca.utility.errors.ViolazioneVincoloException;

/**
 * Implementazione dell'endpoint dei Movimenti (creazione + eliminazione con storno).
 *
 * Come UtenteApiImpl: gli endpoint parlano DTO e mappano le eccezioni sui codici
 * HTTP: ValidazioneException -> 400, EntitaNonTrovataException -> 404,
 * SaldoInsufficienteException / ViolazioneVincoloException -> 409, BusinessException
 * -> 500, eccezione imprevista -> 500 generico. Lo statusCode viaggia nel ResponseDTO.
 */
public class MovimentoApiImpl implements MovimentoApi {
	private static final Logger log = LogManager.getLogger(MovimentoApiImpl.class);

	@EJB
	private CommonController commonController;

	@Override
	public ResponseDTO create(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo create in MovimentoApiImpl");
		try {
			MovimentoResponseDTO movimentoInserito = commonController.creaMovimento(richiestaMovimentoDTO);
			// 201 Created: risorsa nuova creata con successo
			return CostruttoreRisposta.build(movimentoInserito, HttpURLConnection.HTTP_CREATED);
		} catch (ValidazioneException eccezione) {
			// dati in ingresso non validi (o FK inesistente) -> 400 Bad Request
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_BAD_REQUEST);
		} catch (SaldoInsufficienteException eccezione) {
			// fondi insufficienti: il conto non puo' andare in negativo -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (ViolazioneVincoloException eccezione) {
			// vincolo violato (es. FK) -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo create in MovimentoApiImpl");
		}
	}

	@Override
	public ResponseDTO delete(MovimentoRequestDTO richiestaMovimentoDTO) {
		log.debug("inizio metodo delete in MovimentoApiImpl, id={}", richiestaMovimentoDTO.getId());
		try {
			commonController.eliminaMovimento(richiestaMovimentoDTO.getId());
			return CostruttoreRisposta.buildMessaggio("Movimento eliminato correttamente", HttpURLConnection.HTTP_OK);
		} catch (EntitaNonTrovataException eccezione) {
			// movimento inesistente -> 404 Not Found
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_NOT_FOUND);
		} catch (SaldoInsufficienteException eccezione) {
			// lo storno porterebbe il saldo sotto zero -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (ViolazioneVincoloException eccezione) {
			// vincolo violato -> 409 Conflict
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_CONFLICT);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildErrore(eccezione.getMessage(), HttpURLConnection.HTTP_INTERNAL_ERROR);
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildErrore("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		} finally {
			log.debug("uscita dal metodo delete in MovimentoApiImpl");
		}
	}
}
