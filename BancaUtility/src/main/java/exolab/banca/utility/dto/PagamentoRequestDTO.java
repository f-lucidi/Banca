package exolab.banca.utility.dto;

/**
 * DTO grasso dell'ENDPOINT UNICO dei pagamenti (POST
 * /api/movimenti/createPagamento).
 *
 * Un solo oggetto per tutti i tipi: il campo {@link #tipo} (una
 * {@link exolab.banca.utility.constants.TipoPagamentoCostanti}) dice al backend
 * quale operazione eseguire, e la testa smista con uno switch. I campi
 * specifici di un tipo sono NULLABLE: valgono solo per il tipo che li usa (es.
 * {@link #ibanDestinatario} solo per BONIFICO, {@link #gestore} solo per
 * RICARICA). E' voluto - vedi il commento sotto.
 *
 * ATTENZIONE alla validazione: siccome il tipo non e' piu' garantito dalla
 * forma del DTO (come lo era con un DTO per tipo), la coerenza la DEVE imporre
 * la validazione, in DUE direzioni: il sottoinsieme di campi del tipo scelto
 * dev'essere presente, e quelli degli altri tipi devono essere ignorati/vuoti.
 * Senza, si accettano richieste ambigue (un BONIFICO con dentro i campi F24
 * valorizzati).
 *
 * Campi comuni a tutti: {@link #tipo}, {@link #idConto} (conto da addebitare),
 * {@link #emailChiamante}, {@link #importo}.
 */
public class PagamentoRequestDTO implements CredenzialiCarta {

	// ── comuni a tutti i tipi ────────────────────────────────────────────────
	/** Discriminatore: una TipoPagamentoCostanti. Decide lo switch nella testa. */
	private String tipo;
	/** Conto da ADDEBITARE (per il bonifico e' il mittente). */
	private Integer idConto;
	/**
	 * Email di CHI dispone: identifica il chiamante (il ruolo lo rilegge il
	 * backend).
	 */
	private String emailChiamante;
	/**
	 * Importo dell'operazione, sempre positivo (per l'F24 e' l'importo a debito).
	 */
	private Double importo;

	// ── solo BONIFICO ────────────────────────────────────────────────────────
	private String ibanDestinatario;
	private String causale;

	// ── solo RICARICA ────────────────────────────────────────────────────────
	private String gestore;
	private String numeroDestinatario;

	// ── solo F24 ───────────────────────────────────────────────────────────────
	// La SEZIONE e' la DISCRIMINANTE: decide quale codice specifico va valorizzato.
	// I campi condizionati (identificativo/regione/comune) valgono SOLO nella loro
	// sezione e devono restare null nelle altre: la coerenza la impone la
	// validazione.
	/** Sezione F24 (discriminante): ER (Erario), RG (Regione), EL (Ente Locale). */
	private String sezione;

	// campi COMUNI a tutte le sezioni
	/** Codice tributo (4 cifre): comune a tutte le sezioni. */
	private String codiceTributo;
	/** Rata / mese di riferimento (es. 0101): comune a tutte le sezioni. */
	private String rataMeseRiferimento;
	/** Anno di riferimento del tributo (4 cifre): comune a tutte le sezioni. */
	private Integer annoRiferimento;

	// campi CONDIZIONATI dalla sezione (uno solo pertinente per volta)
	/**
	 * Codice atto/ruolo/operazione: FACOLTATIVO e ammesso SOLO in sezione ERARIO
	 * (ER).
	 */
	private String codiceIdentificativo;
	/** Codice regione: OBBLIGATORIO e ammesso SOLO in sezione REGIONE (RG). */
	private String codiceRegione;
	/**
	 * Codice comune (codice catastale, es. H501): OBBLIGATORIO e ammesso SOLO in
	 * sezione ENTE LOCALE (EL).
	 */
	private String codiceComune;

	// ── solo BOLLETTINO (PagoPA) ───────────────────────────────────────────────
	/** Codice avviso IUV: 18 cifre, unico. */
	private String iuv;
	/** Codice fiscale dell'ente creditore. */
	private String cfEnteCreditore;

	// ── solo RID / mandato ─────────────────────────────────────────────────────
	// SOTTOSCRIZIONE (RID_SOTTOSCRIZIONE): credenziali carta (verificate come nel
	// pagamento con carta, via CredenzialiCarta) + il campo comune importo, che qui e'
	// la RATA MENSILE. ADDEBITO (RID_ADDEBITO): solo il RUM (+ eventuale mese YYYYMM);
	// l'importo NON si manda, e' quello fisso salvato sul mandato.
	private String numeroCarta;
	private String pin;
	private String cvv;
	/** Formato MM/AAAA (es. 12/2028). */
	private String dataScadenza;
	private String nomeIntestatario;
	private String cognomeIntestatario;
	/** Riferimento univoco del mandato: valorizzato solo su RID_ADDEBITO. */
	private String rum;

	public String getTipo() {
		return tipo;
	}

	public void setTipo(String tipo) {
		this.tipo = tipo;
	}

	public Integer getIdConto() {
		return idConto;
	}

	public void setIdConto(Integer idConto) {
		this.idConto = idConto;
	}

	public String getEmailChiamante() {
		return emailChiamante;
	}

	public void setEmailChiamante(String emailChiamante) {
		this.emailChiamante = emailChiamante;
	}

	public Double getImporto() {
		return importo;
	}

	public void setImporto(Double importo) {
		this.importo = importo;
	}

	public String getIbanDestinatario() {
		return ibanDestinatario;
	}

	public void setIbanDestinatario(String ibanDestinatario) {
		this.ibanDestinatario = ibanDestinatario;
	}

	public String getCausale() {
		return causale;
	}

	public void setCausale(String causale) {
		this.causale = causale;
	}

	public String getGestore() {
		return gestore;
	}

	public void setGestore(String gestore) {
		this.gestore = gestore;
	}

	public String getNumeroDestinatario() {
		return numeroDestinatario;
	}

	public void setNumeroDestinatario(String numeroDestinatario) {
		this.numeroDestinatario = numeroDestinatario;
	}

	public String getSezione() {
		return sezione;
	}

	public void setSezione(String sezione) {
		this.sezione = sezione;
	}

	public String getCodiceTributo() {
		return codiceTributo;
	}

	public void setCodiceTributo(String codiceTributo) {
		this.codiceTributo = codiceTributo;
	}

	public String getCodiceIdentificativo() {
		return codiceIdentificativo;
	}

	public void setCodiceIdentificativo(String codiceIdentificativo) {
		this.codiceIdentificativo = codiceIdentificativo;
	}

	public String getCodiceRegione() {
		return codiceRegione;
	}

	public void setCodiceRegione(String codiceRegione) {
		this.codiceRegione = codiceRegione;
	}

	public String getCodiceComune() {
		return codiceComune;
	}

	public void setCodiceComune(String codiceComune) {
		this.codiceComune = codiceComune;
	}

	public String getRataMeseRiferimento() {
		return rataMeseRiferimento;
	}

	public void setRataMeseRiferimento(String rataMeseRiferimento) {
		this.rataMeseRiferimento = rataMeseRiferimento;
	}

	public Integer getAnnoRiferimento() {
		return annoRiferimento;
	}

	public void setAnnoRiferimento(Integer annoRiferimento) {
		this.annoRiferimento = annoRiferimento;
	}

	public String getIuv() {
		return iuv;
	}

	public void setIuv(String iuv) {
		this.iuv = iuv;
	}

	public String getCfEnteCreditore() {
		return cfEnteCreditore;
	}

	public void setCfEnteCreditore(String cfEnteCreditore) {
		this.cfEnteCreditore = cfEnteCreditore;
	}

	@Override
	public String getNumeroCarta() {
		return numeroCarta;
	}

	public void setNumeroCarta(String numeroCarta) {
		this.numeroCarta = numeroCarta;
	}

	@Override
	public String getPin() {
		return pin;
	}

	public void setPin(String pin) {
		this.pin = pin;
	}

	@Override
	public String getCvv() {
		return cvv;
	}

	public void setCvv(String cvv) {
		this.cvv = cvv;
	}

	@Override
	public String getDataScadenza() {
		return dataScadenza;
	}

	public void setDataScadenza(String dataScadenza) {
		this.dataScadenza = dataScadenza;
	}

	@Override
	public String getNomeIntestatario() {
		return nomeIntestatario;
	}

	public void setNomeIntestatario(String nomeIntestatario) {
		this.nomeIntestatario = nomeIntestatario;
	}

	@Override
	public String getCognomeIntestatario() {
		return cognomeIntestatario;
	}

	public void setCognomeIntestatario(String cognomeIntestatario) {
		this.cognomeIntestatario = cognomeIntestatario;
	}

	public String getRum() {
		return rum;
	}

	public void setRum(String rum) {
		this.rum = rum;
	}

	@Override
	public String toString() {
		// pin e cvv volutamente esclusi (dati sensibili)
		return "PagamentoRequestDTO [tipo=" + tipo + ", idConto=" + idConto + ", emailChiamante=" + emailChiamante
				+ ", importo=" + importo + ", ibanDestinatario=" + ibanDestinatario + ", causale=" + causale
				+ ", gestore=" + gestore + ", numeroDestinatario=" + numeroDestinatario + ", sezione=" + sezione
				+ ", codiceTributo=" + codiceTributo + ", codiceIdentificativo=" + codiceIdentificativo
				+ ", codiceRegione=" + codiceRegione + ", codiceComune=" + codiceComune + ", rataMeseRiferimento="
				+ rataMeseRiferimento + ", annoRiferimento=" + annoRiferimento + ", iuv=" + iuv + ", cfEnteCreditore="
				+ cfEnteCreditore + ", numeroCarta=" + numeroCarta + ", nomeIntestatario=" + nomeIntestatario
				+ ", cognomeIntestatario=" + cognomeIntestatario + ", rum=" + rum + "]";
	}
}
