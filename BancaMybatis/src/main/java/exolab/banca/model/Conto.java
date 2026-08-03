package exolab.banca.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Modello del conto (tabella CONTO).
 *
 * senza annotazioni: il legame con tabella e colonne e' nel mapper XML (conto.xml).
 *
 * DUE FK in uscita, entrambe mappate come ASSOCIAZIONE:
 * <ul>
 *   <li>ID_UTENTE (NOT NULL) -> {@link Utente} utente: il titolare del conto;</li>
 *   <li>ID_CARTA (NULLABLE, UNIQUE) -> {@link Carta} carta: opzionale, 1-a-1.</li>
 * </ul>
 *
 * Colonne: ID -> id, IBAN (NOT NULL UNIQUE) -> iban, INTESTATARIO (NOT NULL) ->
 * intestatario, SALDO (NUMBER(15,2), DEFAULT 0, CHECK >= 0) -> saldo (Double),
 * DATA_ULTIMO_AGGIORNAMENTO (TIMESTAMP, NOT NULL) -> dataUltimoAggiornamento.
 * Il SALDO lo gestisce il server: DEFAULT 0 alla create, non modificabile via
 * update del conto (cambia con i Movimenti). La dataUltimoAggiornamento la valorizza
 * il server (LocalDateTime.now()) a ogni scrittura del conto, saldo incluso: segna
 * l'ultima attivita' sul conto.
 */
public class Conto {

	private Integer id;
	private String iban;
	private String intestatario;
	private Double saldo;
	// timestamp dell'ultima attivita' sul conto (create/update/variazione saldo): lo valorizza il server
	private LocalDateTime dataUltimoAggiornamento;
	// FK ID_CARTA (opzionale): association verso Carta
	private Carta carta;
	// FK ID_UTENTE (obbligatoria): association verso Utente (titolare)
	private Utente utente;
	// FK ID_STATO (obbligatoria, NOT NULL DEFAULT 1 = attivo): association verso Stato.
	// NON si scrive con insert/update: cambia solo via disattiva/riattiva
	private Stato stato;

	public Conto() {
	}

	public Conto(String iban, String intestatario, Carta carta, Utente utente) {
		this.iban = iban;
		this.intestatario = intestatario;
		this.carta = carta;
		this.utente = utente;
	}

	public Integer getId() {
		return id;
	}

	public void setId(Integer id) {
		this.id = id;
	}

	public String getIban() {
		return iban;
	}

	public void setIban(String iban) {
		this.iban = iban;
	}

	public String getIntestatario() {
		return intestatario;
	}

	public void setIntestatario(String intestatario) {
		this.intestatario = intestatario;
	}

	public Double getSaldo() {
		return saldo;
	}

	public void setSaldo(Double saldo) {
		this.saldo = saldo;
	}

	public LocalDateTime getDataUltimoAggiornamento() {
		return dataUltimoAggiornamento;
	}

	public void setDataUltimoAggiornamento(LocalDateTime dataUltimoAggiornamento) {
		this.dataUltimoAggiornamento = dataUltimoAggiornamento;
	}

	public Carta getCarta() {
		return carta;
	}

	public void setCarta(Carta carta) {
		this.carta = carta;
	}

	public Utente getUtente() {
		return utente;
	}

	public void setUtente(Utente utente) {
		this.utente = utente;
	}

	public Stato getStato() {
		return stato;
	}

	public void setStato(Stato stato) {
		this.stato = stato;
	}

	@Override
	public String toString() {
		return "Conto [id=" + id + ", iban=" + iban + ", intestatario=" + intestatario + ", saldo=" + saldo
				+ ", dataUltimoAggiornamento=" + dataUltimoAggiornamento + ", carta=" + carta + ", utente=" + utente
				+ ", stato=" + stato + "]";
	}

	// identita' per id (come le entity di Libreria): stabile e senza rischio di
	// ricorsione con le association. Due Conto sono "uguali" se hanno lo stesso id.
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
		Conto other = (Conto) obj;
		return Objects.equals(id, other.id);
	}
}
