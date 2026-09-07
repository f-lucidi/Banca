package exolab.banca.utility.dto;

/**
 * DTO di INPUT per un PAGAMENTO CON CARTA disposto da un sistema ESTERNO (es. la
 * libreria). La carta identifica il conto da ADDEBITARE: una gamba sola, un movimento
 * di tipo PAGAMENTO. Nessun emailChiamante - il chiamante e' una macchina, non un Utente.
 *
 * Le credenziali carta sono ANNIDATE nel campo {@link #carta} (blocco
 * {@link CredenzialiCartaDTO}): nel JSON stanno sotto {@code "carta": { ... }}.
 * L'importo e la causale restano top-level. L'importo e' sempre POSITIVO (il segno lo
 * mette il tipo transazione); la causale e' opzionale (se assente la sintetizza il server).
 *
 * TODO idempotenza: aggiungere riferimentoEsterno (String, obbligatorio) + colonna
 * RIFERIMENTO_ESTERNO UNIQUE su MOVIMENTO. Senza, un retry del chiamante raddoppia l'addebito.
 */
public class PagamentoCartaRequestDTO {

	/** Credenziali carta annidate: nel JSON e' l'oggetto "carta". */
	private CredenzialiCartaDTO carta;

	// ── pagamento ─────────────────────────────────────────────────────────────
	/** Importo da addebitare, sempre positivo. */
	private Double importo;
	/** Opzionale: se assente la sintetizza il server. */
	private String causale;

	public CredenzialiCartaDTO getCarta() {
		return carta;
	}

	public void setCarta(CredenzialiCartaDTO carta) {
		this.carta = carta;
	}

	public Double getImporto() {
		return importo;
	}

	public void setImporto(Double importo) {
		this.importo = importo;
	}

	public String getCausale() {
		return causale;
	}

	public void setCausale(String causale) {
		this.causale = causale;
	}

	@Override
	public String toString() {
		// le credenziali (con pin/cvv) le maschera gia' il toString di CredenzialiCartaDTO
		return "PagamentoCartaRequestDTO [carta=" + carta + ", importo=" + importo + ", causale=" + causale + "]";
	}
}
