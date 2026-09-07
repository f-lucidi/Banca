package exolab.banca.mapper;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.OtpVerifica;

/**
 * Mapper MyBatis dell'entita' OtpVerifica (namespace =
 * exolab.banca.mapper.OtpVerificaMapper, collegato a otpVerifica.xml).
 *
 * Flusso: invalidaPrecedenti + insert alla generazione (resta al massimo un OTP
 * vivo per utente), findValidoByUtenteECodice come verifica, marcaUtilizzato per
 * bruciare l'OTP dopo una verifica riuscita (usa-e-getta).
 */
public interface OtpVerificaMapper {

	/**
	 * Inserisce un OTP. Si scrivono solo ID_UTENTE e CODICE: DATA_CREAZIONE,
	 * DATA_SCADENZA (+5 min) e UTILIZZATO li valorizza il DB coi DEFAULT.
	 * useGeneratedKeys riporta l'id sull'oggetto.
	 */
	void insert(OtpVerifica otp);

	/**
	 * Brucia tutti gli OTP ancora vivi dell'utente (UTILIZZATO 0 -> 1). Da chiamare
	 * PRIMA di generarne uno nuovo, cosi' resta al massimo un OTP valido per utente:
	 * la verifica puo' allora essere una select single-row senza ORDER BY/FETCH.
	 */
	void invalidaPrecedenti(@Param("idUtente") Integer idUtente);

	/**
	 * Recupera l'OTP ancora NON utilizzato che combacia con utente + codice. Grazie
	 * a invalidaPrecedenti ne esiste al massimo uno, quindi ritorna la singola riga
	 * (o null se non trovato). La scadenza NON e' filtrata qui: si controlla lato
	 * controller su dataScadenza, per distinguere "codice errato" (null) da
	 * "codice scaduto".
	 */
	OtpVerifica findValidoByUtenteECodice(@Param("idUtente") Integer idUtente, @Param("codice") String codice);

	/**
	 * Brucia l'OTP dopo una verifica riuscita: UTILIZZATO = 1. Individuato per id.
	 */
	void marcaUtilizzato(@Param("id") Integer id);
}
