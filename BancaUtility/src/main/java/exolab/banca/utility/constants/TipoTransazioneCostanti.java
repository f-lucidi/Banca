package exolab.banca.utility.constants;

import java.util.List;

/**
 * Descrizioni ammesse dei TipoTransazione (tabella TIPO_TRANSAZIONE), centralizzate
 * come {@link RegexCostanti} e {@link ApiPaths}.
 *
 * Sono le stringhe che il DB memorizza nella colonna DESCRIZIONE e su cui il
 * calcolo del saldo decide il segno del movimento (accredito vs addebito). Qui sta
 * anche la CLASSIFICAZIONE per segno ({@link #ACCREDITI}/{@link #ADDEBITI}): e' il
 * posto dove i tipi sono diversificati, cosi' chi calcola il saldo la consuma senza
 * ripeterla.
 *
 * I campi di un'interfaccia sono implicitamente {@code public static final}.
 * Da usare SOLO via nome qualificato (es. {@code TipoTransazioneCostanti.DEPOSITO}).
 */
public interface TipoTransazioneCostanti {
	
	String CAUSALE_RICARICA = "Ricarica telefonica";

	/** Versamento di denaro sul conto: ACCREDITO (+). */
	String DEPOSITO = "DEPOSITO";

	/** Prelievo di denaro dal conto: ADDEBITO (-). */
	String PRELIEVO = "PRELIEVO";

	/** Bonifico ricevuto: ACCREDITO (+). */
	String BONIFICO_ENTRATA = "BONIFICO_ENTRATA";

	/** Bonifico disposto verso altri: ADDEBITO (-). */
	String BONIFICO_USCITA = "BONIFICO_USCITA";

	/** Pagamento generico (es. POS): ADDEBITO (-). */
	String PAGAMENTO = "PAGAMENTO";

	/** Ricarica telefonica: ADDEBITO (-). */
	String RICARICA = "RICARICA";

	/** Pagamento modello F24 (tributi): ADDEBITO (-). */
	String F24 = "F24";

	/** Pagamento di un bollettino/avviso PagoPA: ADDEBITO (-). */
	String BOLLETTINO = "BOLLETTINO";

	/** Addebito diretto su mandato RID (rata mensile dell'abbonamento): ADDEBITO (-). */
	String RID = "RID";

	// liste immutabili dei tipi per segno: List.of crea la lista dagli elementi passati
	/** Tipi che ACCREDITANO (+) il conto. */
	List<String> ACCREDITI = List.of(DEPOSITO, BONIFICO_ENTRATA);

	/** Tipi che ADDEBITANO (-) il conto. */
	List<String> ADDEBITI = List.of(PRELIEVO, BONIFICO_USCITA, PAGAMENTO, RICARICA, F24, BOLLETTINO, RID);
}
