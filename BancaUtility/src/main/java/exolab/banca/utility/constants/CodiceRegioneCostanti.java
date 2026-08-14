package exolab.banca.utility.constants;

import java.util.List;

/**
 * Codici regione ammessi nella sezione REGIONE (RG) dell'F24, centralizzati come
 * {@link SezioneF24Costanti} per le sezioni e {@link GestoreCostanti} per i gestori.
 *
 * Sono i codici della "Tabella dei codici regione" dell'Agenzia delle Entrate: due
 * cifre, con Bolzano e Trento distinte dalle rispettive province autonome. Come per le
 * sezioni, la whitelist e' un VALORE (non un'entita' a DB): la validazione controlla
 * l'appartenenza a questa lista e la tendina del frontend ne prende le opzioni, cosi'
 * i valori accettati dal backend e quelli mostrati dal form non divergono mai.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code CodiceRegioneCostanti.LAZIO}).
 */
public interface CodiceRegioneCostanti {

	String ABRUZZO = "01";
	String BASILICATA = "02";
	String BOLZANO = "03";
	String CALABRIA = "04";
	String CAMPANIA = "05";
	String EMILIA_ROMAGNA = "06";
	String FRIULI_VENEZIA_GIULIA = "07";
	String LAZIO = "08";
	String LIGURIA = "09";
	String LOMBARDIA = "10";
	String MARCHE = "11";
	String MOLISE = "12";
	String PIEMONTE = "13";
	String PUGLIA = "14";
	String SARDEGNA = "15";
	String SICILIA = "16";
	String TOSCANA = "17";
	String TRENTO = "18";
	String UMBRIA = "19";
	String VALLE_AOSTA = "20";
	String VENETO = "21";

	/** Lista immutabile dei codici regione ammessi: la validazione controlla l'appartenenza a questa. */
	List<String> CODICI_REGIONE_AMMESSI = List.of(ABRUZZO, BASILICATA, BOLZANO, CALABRIA, CAMPANIA, EMILIA_ROMAGNA,
			FRIULI_VENEZIA_GIULIA, LAZIO, LIGURIA, LOMBARDIA, MARCHE, MOLISE, PIEMONTE, PUGLIA, SARDEGNA, SICILIA,
			TOSCANA, TRENTO, UMBRIA, VALLE_AOSTA, VENETO);
}
