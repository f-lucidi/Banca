package exolab.banca.utility.dto;

import java.time.LocalDateTime;

/**
 * DTO di RISPOSTA della sottoscrizione: la RICEVUTA del mandato creato, che
 * finisce dentro ResponseDTO.data. Il RUM e' il riferimento univoco che il
 * client conserva e rispedisce a ogni addebito mensile. L'esito HTTP (201) sta
 * nell'envelope ResponseDTO, non qui.
 *
 * Rappresentazione MAGRA e pensata per il consumer ESTERNO: niente dati carta,
 * conto o utente, e nemmeno l'importo mensile (lo ha mandato lui, lo conosce
 * gia'). Solo cio' che non aveva prima: il RUM con cui pilotera' gli addebiti,
 * piu' la data di sottoscrizione decisa dal server.
 */
public class MandatoResponseDTO {

	/** Riferimento univoco del mandato, generato dal backend. */
	private String rum;

	/** Quando il mandato e' stato sottoscritto (deciso dal server). */
	private LocalDateTime dataSottoscrizione;

	public String getRum() {
		return rum;
	}

	public void setRum(String rum) {
		this.rum = rum;
	}

	public LocalDateTime getDataSottoscrizione() {
		return dataSottoscrizione;
	}

	public void setDataSottoscrizione(LocalDateTime dataSottoscrizione) {
		this.dataSottoscrizione = dataSottoscrizione;
	}

	@Override
	public String toString() {
		return "MandatoResponseDTO [rum=" + rum + ", dataSottoscrizione=" + dataSottoscrizione + "]";
	}
}
