package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA per il Conto: la forma con cui il conto esce dalle API.
 *
 * Rappresentazione RICCA: utente e carta come DTO annidati (UtenteResponseDTO,
 * CartaResponseDTO), come Utente annida Ruolo. Il saldo e' esposto (Double), come
 * pure la dataUltimoAggiornamento (ultima attivita' sul conto, saldo incluso).
 * La carta puo' essere null (conto senza carta associata).
 */
public class ContoResponseDTO {

	private Integer id;
	private String iban;
	private String intestatario;
	private Double saldo;
	private LocalDateTime dataUltimoAggiornamento;
	private UtenteResponseDTO utente;
	private CartaResponseDTO carta;
	// stato annidato (1 attivo / 2 disattivato): il cliente vede solo i conti attivi,
	// l'operatore li vede tutti e ci disegna sopra il flag
	private StatoResponseDTO stato;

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

	public UtenteResponseDTO getUtente() {
		return utente;
	}

	public void setUtente(UtenteResponseDTO utente) {
		this.utente = utente;
	}

	public CartaResponseDTO getCarta() {
		return carta;
	}

	public void setCarta(CartaResponseDTO carta) {
		this.carta = carta;
	}

	public StatoResponseDTO getStato() {
		return stato;
	}

	public void setStato(StatoResponseDTO stato) {
		this.stato = stato;
	}

	@Override
	public String toString() {
		return "ContoResponseDTO [id=" + id + ", iban=" + iban + ", intestatario=" + intestatario + ", saldo=" + saldo
				+ ", dataUltimoAggiornamento=" + dataUltimoAggiornamento + ", utente=" + utente + ", carta=" + carta
				+ ", stato=" + stato + "]";
	}
}
