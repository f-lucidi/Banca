package exolab.banca.crud;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.OtpVerificaMapper;
import exolab.banca.model.OtpVerifica;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Repository dell'entita' OtpVerifica.
 *
 * NON possiede la SqlSession: arriva come PARAMETRO da chi ha aperto la
 * transazione. Senza stato, si istanzia al volo come MandatoRepository.
 */
public class OtpVerificaRepository {
	private static final Logger log = LogManager.getLogger(OtpVerificaRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private OtpVerificaMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(OtpVerificaMapper.class);
	}

	/**
	 * Inserisce l'OTP e lo ritorna. useGeneratedKeys valorizza l'id sull'oggetto.
	 * Il CHECK a DB su CODICE (2 cifre) o la FK id_utente inesistente diventano
	 * PersistenceException -> VIOLAZIONE_VINCOLO (409), come l'insert mandato.
	 */
	public OtpVerifica insert(SqlSession sessione, OtpVerifica otp) throws BusinessException {
		log.debug("[OtpVerificaRepository] insert - START, idUtente={}", otp.getUtente().getId());
		try {
			getMapper(sessione).insert(otp);
			log.debug("[OtpVerificaRepository] insert - OK, id={}", otp.getId());
			return otp;
		} catch (PersistenceException eccezione) {
			log.error("[OtpVerificaRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante il salvataggio dell'OTP", eccezione);
		} catch (Exception eccezione) {
			log.error("[OtpVerificaRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio dell'OTP", eccezione);
		}
	}

	/**
	 * Brucia gli OTP ancora vivi dell'utente prima di generarne uno nuovo, cosi'
	 * resta al massimo un OTP valido per utente. Non possiede la sessione, la
	 * riceve dal chiamante che ha aperto la transazione.
	 */
	public void invalidaPrecedenti(SqlSession sessione, Integer idUtente) throws BusinessException {
		log.debug("[OtpVerificaRepository] invalidaPrecedenti - START, idUtente={}", idUtente);
		try {
			getMapper(sessione).invalidaPrecedenti(idUtente);
			log.debug("[OtpVerificaRepository] invalidaPrecedenti - OK");
		} catch (PersistenceException eccezione) {
			log.error("[OtpVerificaRepository] invalidaPrecedenti - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'invalidazione degli OTP precedenti", eccezione);
		} catch (Exception eccezione) {
			log.error("[OtpVerificaRepository] invalidaPrecedenti - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'invalidazione degli OTP precedenti", eccezione);
		}
	}

	/**
	 * Recupera l'OTP non usato che combacia con utente + codice. A DIFFERENZA di
	 * findByRum: sul non trovato NON lancia 404, RITORNA null - "codice
	 * errato/scaduto" e' un esito di dominio che il controller tradurra' in errore
	 * di verifica, non un guasto tecnico. Gli errori tecnici (I/O, SQL) diventano
	 * BusinessException (500).
	 */
	public OtpVerifica findValidoByUtenteECodice(SqlSession sessione, Integer idUtente, String codice)
			throws BusinessException {
		log.debug("[OtpVerificaRepository] findValidoByUtenteECodice - START, idUtente={}", idUtente);
		try {
			return getMapper(sessione).findValidoByUtenteECodice(idUtente, codice);
		} catch (Exception eccezione) {
			log.error("[OtpVerificaRepository] findValidoByUtenteECodice - ERRORE", eccezione);
			throw new BusinessException("Errore durante la verifica dell'OTP", eccezione);
		}
	}

	/**
	 * Brucia l'OTP (UTILIZZATO = 1) dopo una verifica riuscita. Non possiede la
	 * sessione, la riceve dal chiamante che ha aperto la transazione.
	 */
	public void marcaUtilizzato(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[OtpVerificaRepository] marcaUtilizzato - START, id={}", id);
		try {
			getMapper(sessione).marcaUtilizzato(id);
			log.debug("[OtpVerificaRepository] marcaUtilizzato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[OtpVerificaRepository] marcaUtilizzato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante il consumo dell'OTP", eccezione);
		} catch (Exception eccezione) {
			log.error("[OtpVerificaRepository] marcaUtilizzato - ERRORE", eccezione);
			throw new BusinessException("Errore durante il consumo dell'OTP", eccezione);
		}
	}
}
