package exolab.banca.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Modello della carta (tabella CARTA).
 *
 * senza annotazioni: come gli altri model, il legame con tabella e colonne lo
 * definisco a mano nel mapper XML (carta.xml). Qui ci sono solo i campi e i
 * getter/setter che MyBatis usera' per popolare/leggere l'oggetto.
 *
 * FK in uscita: ID_UTENTE_INTESTATARIO (NOT NULL) -> associazione {@link Utente}
 * intestatario, il TITOLARE della carta. NON per forza il titolare del conto: la
 * carta aggiuntiva ha un intestatario diverso dal titolare del conto a cui e' legata.
 * Il CONTO continua a puntare alla carta via CONTO.ID_CARTA (UNIQUE, 1-a-1).
 *
 * Colonne: ID (NUMBER) -> id, NUMERO_CARTA (VARCHAR2, NOT NULL UNIQUE) ->
 * numeroCarta, PIN (VARCHAR2) -> pin, CVV (CHAR(3), CHECK numerico) -> cvv,
 * DATA_SCADENZA (DATE) -> dataScadenza. pin e cvv sono String (non int) per
 * preservare eventuali zeri iniziali. Il nome/cognome dell'intestatario NON sono
 * colonne di CARTA: si leggono dall'Utente associato, per non ripetere il dato.
 */
public class Carta {

	private Integer id;
	private String numeroCarta;
	private String pin;
	private String cvv;
	private LocalDate dataScadenza;
	// FK ID_UTENTE_INTESTATARIO (obbligatoria): association verso Utente (titolare della carta)
	private Utente intestatario;

	public Carta() {
	}

	public Carta(String numeroCarta, String pin, String cvv, LocalDate dataScadenza) {
		this.numeroCarta = numeroCarta;
		this.pin = pin;
		this.cvv = cvv;
		this.dataScadenza = dataScadenza;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	public String getPin() {
		return pin;
	}

	public void setPin(String pin) {
		this.pin = pin;
	}

	public String getCvv() {
		return cvv;
	}

	public void setCvv(String cvv) {
		this.cvv = cvv;
	}

	public LocalDate getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(LocalDate dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	public Utente getIntestatario() {
		return intestatario;
	}

	public void setIntestatario(Utente intestatario) {
		this.intestatario = intestatario;
	}

	@Override
	public String toString() {
		// pin e cvv volutamente esclusi (dati sensibili): l'entity viene loggata dal repository
		return "Carta [id=" + id + ", numeroCarta=" + numeroCarta + ", dataScadenza=" + dataScadenza + ", intestatario="
				+ intestatario + "]";
	}

	// identita' per id (come le entity di Libreria): stabile e senza rischio di
	// ricorsione. Due Carta sono "uguali" se hanno lo stesso id.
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
		Carta other = (Carta) obj;
		return Objects.equals(id, other.id);
	}
}
