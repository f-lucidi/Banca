package exolab.banca.utility.dto;

import java.time.LocalDate;

/**
 * DTO di INPUT per la creazione di una Carta.
 *
 * NON contiene l'id: in creazione lo genera il DB (colonna IDENTITY). Carta non
 * ha FK in uscita, quindi nessun riferimento ad altre entita'.
 *
 * toString NON stampa pin e cvv (dati sensibili): il controller logga il DTO in
 * ingresso, quindi vanno tenuti fuori dai log.
 */
public class CartaRequestDTO {

	// presente in UPDATE (id nel body); in CREATE resta null (lo genera il DB)
	private Integer id;
	private String numeroCarta;
	private String pin;
	private String cvv;
	private LocalDate dataScadenza;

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

	@Override
	public String toString() {
		// pin e cvv volutamente esclusi (dati sensibili)
		return "CartaRequestDTO [id=" + id + ", numeroCarta=" + numeroCarta + ", dataScadenza=" + dataScadenza + "]";
	}
}
