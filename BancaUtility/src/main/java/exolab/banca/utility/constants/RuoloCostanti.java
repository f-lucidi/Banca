package exolab.banca.utility.constants;

/**
 * Descrizioni dei ruoli (tabella RUOLO), centralizzate come {@link ApiPaths} e
 * {@link TipoTransazioneCostanti}.
 *
 * Sono le stringhe che il DB memorizza nella colonna descrizione del ruolo, e su cui
 * si distingue l'operatore di banca dal cliente. Il confronto va fatto in modo
 * tollerante (trim + equalsIgnoreCase), come gia' fa il frontend.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code RuoloCostanti.ADMIN}).
 */
public interface RuoloCostanti {

	/** Operatore di banca: gestisce utenti e conti. */
	String ADMIN = "ADMIN";
}
