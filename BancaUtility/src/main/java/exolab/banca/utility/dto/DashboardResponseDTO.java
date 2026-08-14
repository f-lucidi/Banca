package exolab.banca.utility.dto;

import java.util.List;

/**
 * DTO di RISPOSTA della dashboard: tutto cio' che serve al mount, in UNA chiamata
 * sola, al posto delle due o tre di prima (getAllUtenti + getAllConti per l'operatore,
 * getAllConti + getAllTipi per il cliente).
 *
 * Non e' la rappresentazione di una riga a DB: e' un CONTENITORE di risposta, e per
 * questo non ha un id - non esiste una "dashboard 7" da recuperare per chiave, il
 * contenuto lo determina il chiamante.
 *
 * Non porta nemmeno ruolo e id del chiamante: il frontend li ha gia' dalla risposta del
 * login, e sceglie la dashboard da mostrare PRIMA di chiamare questo endpoint.
 * Rimandarglieli sarebbe ripetere un dato che ha in mano.
 *
 * Un DTO solo per i due ruoli, non due classi: la forma e' sempre questa, cambia cosa
 * viene popolato. Il ramo che NON compete al chiamante resta null - non lista vuota,
 * cosi' il frontend distingue "non ti spetta" da "non ce ne sono".
 *
 * - operatore: {@link #utenti} popolata, {@link #conti} e {@link #tipiTransazione} null.
 *   I conti NON arrivano al mount: di ciascun utente basta il conteggio che porta
 *   UtenteResponseDTO, e i conti veri si chiedono al click sulla riga.
 * - cliente: {@link #conti} (i suoi) e {@link #tipiTransazione} popolate, {@link #utenti} null.
 *
 * Le liste riusano i DTO di risposta gia' esistenti invece di DTO di riga dedicati:
 * il payload per riga resta quello di oggi, il guadagno sta nei round-trip risparmiati
 * e nei conti non caricati al mount. Chi legge una riga da qui la puo' passare alle
 * form esattamente come faceva con getAllUtenti/getAllConti.
 */
public class DashboardResponseDTO {

	/**
	 * UNA PAGINA di utenti: popolata SOLO per l'operatore, null per il cliente. Quanti
	 * ne contiene lo decide il limite chiesto, non quanti ne esistono.
	 */
	private List<UtenteResponseDTO> utenti;

	/**
	 * Quanti utenti esistono in tutto, oltre la pagina. Solo per l'operatore.
	 *
	 * E' l'unico dato di questo DTO che NON si puo' ricavare da cio' che c'e' gia':
	 * {@code utenti.size()} vale 20 mentre il totale puo' essere 4000, ed e' con questo
	 * numero che il frontend sa quante pagine disegnare. Prima della paginazione era
	 * derivabile, e infatti non c'era.
	 */
	private Integer totaleUtenti;

	/** Elenco conti del cliente: popolato SOLO per il cliente, null per l'operatore. */
	private List<ContoResponseDTO> conti;

	/**
	 * Tipi transazione, solo per il cliente. Sono dati statici di lookup che servono a
	 * tradurre DEPOSITO/PRELIEVO/PAGAMENTO nel rispettivo id: tre righe che oggi
	 * costano una chiamata a parte, e che qui viaggiano gratis.
	 */
	private List<TipoTransazioneResponseDTO> tipiTransazione;

	/**
	 * Gestori telefonici ammessi, solo per il cliente. Come {@link #tipiTransazione}:
	 * lookup statico che popola la tendina della ricarica e qui viaggia gratis, senza
	 * una chiamata a parte.
	 */
	private List<GestoreTelefonicoResponseDTO> gestoriTelefonici;

	/** Tagli di ricarica (importi fissi) ammessi, solo per il cliente. Come {@link #gestoriTelefonici}. */
	private List<TaglioRicaricaResponseDTO> tagliRicarica;

	public List<UtenteResponseDTO> getUtenti() {
		return utenti;
	}

	public void setUtenti(List<UtenteResponseDTO> utenti) {
		this.utenti = utenti;
	}

	public Integer getTotaleUtenti() {
		return totaleUtenti;
	}

	public void setTotaleUtenti(Integer totaleUtenti) {
		this.totaleUtenti = totaleUtenti;
	}

	public List<ContoResponseDTO> getConti() {
		return conti;
	}

	public void setConti(List<ContoResponseDTO> conti) {
		this.conti = conti;
	}

	public List<TipoTransazioneResponseDTO> getTipiTransazione() {
		return tipiTransazione;
	}

	public void setTipiTransazione(List<TipoTransazioneResponseDTO> tipiTransazione) {
		this.tipiTransazione = tipiTransazione;
	}

	public List<GestoreTelefonicoResponseDTO> getGestoriTelefonici() {
		return gestoriTelefonici;
	}

	public void setGestoriTelefonici(List<GestoreTelefonicoResponseDTO> gestoriTelefonici) {
		this.gestoriTelefonici = gestoriTelefonici;
	}

	public List<TaglioRicaricaResponseDTO> getTagliRicarica() {
		return tagliRicarica;
	}

	public void setTagliRicarica(List<TaglioRicaricaResponseDTO> tagliRicarica) {
		this.tagliRicarica = tagliRicarica;
	}

	@Override
	public String toString() {
		return "DashboardResponseDTO [utenti=" + utenti + ", totaleUtenti=" + totaleUtenti + ", conti=" + conti
				+ ", tipiTransazione=" + tipiTransazione + ", gestoriTelefonici=" + gestoriTelefonici
				+ ", tagliRicarica=" + tagliRicarica + "]";
	}
}
