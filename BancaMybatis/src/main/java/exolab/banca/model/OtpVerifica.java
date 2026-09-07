package exolab.banca.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Modello dell'OTP di verifica (tabella OTP_VERIFICA).
 *
 * Come gli altri model: nessuna annotazione, il legame tabella/colonne sta nel
 * mapper XML (otpVerifica.xml). Qui solo campi + getter/setter.
 *
 * FK in uscita: ID_UTENTE (NOT NULL) -> association {@link Utente}, il
 * destinatario del codice. In INSERT serve solo il suo id (#{utente.id}).
 *
 * Colonne: ID -> id; CODICE (CHAR(2), CHECK '^[0-9]{2}$') -> codice (2 cifre,
 * gia' con lo zero iniziale); DATA_CREAZIONE / DATA_SCADENZA (TIMESTAMP, con
 * DEFAULT a DB: creazione = adesso, scadenza = adesso + 5 min) -> dataCreazione
 * / dataScadenza; UTILIZZATO (NUMBER(1), CHECK IN (0,1)) -> utilizzato (flag
 * usa-e-getta: 0 valido, 1 gia' consumato). Su INSERT si scrivono solo utente e
 * codice: gli altri li valorizza il DB, si rileggono in fase di verifica.
 */
public class OtpVerifica {

	private Integer id;
	private String codice;
	private LocalDateTime dataCreazione;
	private LocalDateTime dataScadenza;
	private Integer utilizzato;

	// FK ID_UTENTE (obbligatoria): association verso l'Utente a cui e' destinato l'OTP
	private Utente utente;

	public OtpVerifica() {
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getCodice() {
		return codice;
	}

	public void setCodice(String codice) {
		this.codice = codice;
	}

	public LocalDateTime getDataCreazione() {
		return dataCreazione;
	}

	public void setDataCreazione(LocalDateTime dataCreazione) {
		this.dataCreazione = dataCreazione;
	}

	public LocalDateTime getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(LocalDateTime dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	public Integer getUtilizzato() {
		return utilizzato;
	}

	public void setUtilizzato(Integer utilizzato) {
		this.utilizzato = utilizzato;
	}

	public Utente getUtente() {
		return utente;
	}

	public void setUtente(Utente utente) {
		this.utente = utente;
	}

	@Override
	public String toString() {
		return "OtpVerifica [id=" + id + ", codice=" + codice + ", dataCreazione=" + dataCreazione + ", dataScadenza="
				+ dataScadenza + ", utilizzato=" + utilizzato + ", utente=" + utente + "]";
	}

	// identita' per id (come le altre entity): stabile e senza ricorsione con le
	// association. Due OtpVerifica sono "uguali" se hanno lo stesso id.
	@Override
	public int hashCode() {
		return Objects.hash(id);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (null == obj)
			return false;
		if (getClass() != obj.getClass())
			return false;
		OtpVerifica other = (OtpVerifica) obj;
		return Objects.equals(id, other.id);
	}
}
