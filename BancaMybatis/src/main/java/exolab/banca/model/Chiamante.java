package exolab.banca.model;

/**
 * IDENTITA' del CHIAMANTE per la sola AUTORIZZAZIONE: il minimo che serve a
 * rispondere "cosa posso fare", senza trascinarsi dietro tutto l'{@link Utente}.
 *
 * I controlli di {@code AutorizzazioneValidator} leggono SOLO tre cose: l'{@code id}
 * (confronto di proprieta'), la {@code ruoloDescrizione} (operatore?) e l'
 * {@code idStato} (attivo?). Nome, cognome, email, cf, codice account e soprattutto
 * l'hash della PASSWORD non c'entrano nulla con l'autorizzazione: tenerli fuori e'
 * least-data, e rende esplicito che qui si decide, non si espone l'anagrafica.
 *
 * Grafo APPIATTITO: invece di {@code Utente -> Ruolo -> Stato} porta i due valori
 * gia' risolti (descrizione del ruolo, id dello stato). La POLICY resta in Java
 * (chi confronta con {@link exolab.banca.utility.constants.RuoloCostanti#ADMIN} e
 * {@link exolab.banca.utility.constants.StatoCostanti#DISATTIVATO} e'
 * l'AutorizzazioneValidator): questo oggetto trasporta i dati, non decide.
 */
public class Chiamante {

	private final Integer id;
	private final String ruoloDescrizione;
	private final Integer idStato;

	public Chiamante(Integer id, String ruoloDescrizione, Integer idStato) {
		this.id = id;
		this.ruoloDescrizione = ruoloDescrizione;
		this.idStato = idStato;
	}

	/**
	 * Proietta un {@link Utente} gia' letto (con ruolo e stato agganciati dal join)
	 * sul solo sotto-insieme che serve all'autorizzazione. {@code null} in ingresso
	 * (chiamante non trovato) -> {@code null} in uscita, cosi'
	 * {@code verificaChiamanteAttivo} lo respinge come prima. Ruolo o stato non
	 * agganciati diventano campi {@code null}: la stessa lettura che facevano i
	 * controlli sull'Utente.
	 */
	public static Chiamante da(Utente utente) {
		if (null == utente) {
			return null;
		}
		String ruoloDescrizione = null != utente.getRuolo() ? utente.getRuolo().getDescrizione() : null;
		Integer idStato = null != utente.getStato() ? utente.getStato().getId() : null;
		return new Chiamante(utente.getId(), ruoloDescrizione, idStato);
	}

	public Integer getId() {
		return id;
	}

	public String getRuoloDescrizione() {
		return ruoloDescrizione;
	}

	public Integer getIdStato() {
		return idStato;
	}

	@Override
	public String toString() {
		// niente PII: solo cio' che serve a decidere e a tracciare nel log del server
		return "Chiamante [id=" + id + ", ruoloDescrizione=" + ruoloDescrizione + ", idStato=" + idStato + "]";
	}
}
