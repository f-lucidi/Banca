package exolab.banca.utility.constants;

import java.util.List;

/**
 * Sezioni ammesse del modello F24, centralizzate come {@link GestoreCostanti} per la
 * ricarica e {@link TipoTransazioneCostanti} per i movimenti.
 *
 * La sezione e' un VALORE, non un'entita' a DB: non ha id ne' ciclo di vita, e l'F24
 * la scrive tale e quale nella causale del movimento (percorso "solo causale", nessuna
 * tabella dedicata). Qui sta la whitelist su cui {@code PagamentoValidation} controlla
 * l'appartenenza e da cui la tendina del frontend prende le opzioni: un solo posto,
 * cosi' i valori accettati dal backend e quelli mostrati dal form non divergono mai -
 * esattamente come per i gestori telefonici.
 *
 * I codici (ER/RG/EL) sono quelli del modello F24 reale: Erario, Regioni, Enti Locali.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code SezioneF24Costanti.ERARIO}).
 */
public interface SezioneF24Costanti {

	/** Sezione ERARIO: tributi statali (IRPEF, IVA, ...). */
	String ERARIO = "ER";
	/** Sezione REGIONI: tributi regionali (addizionale regionale, ...). */
	String REGIONE = "RG";
	/** Sezione ENTI LOCALI: tributi comunali (IMU, TARI, ...). */
	String ENTE_LOCALE = "EL";

	/** Lista immutabile delle sezioni ammesse: la validazione controlla l'appartenenza a questa. */
	List<String> SEZIONI_AMMESSE = List.of(ERARIO, REGIONE, ENTE_LOCALE);
}
