package exolab.banca.utility.constants;

import java.util.List;

/**
 * Valori ammessi del campo {@code tipo} di {@link exolab.banca.utility.dto.PagamentoRequestDTO}:
 * il DISCRIMINATORE su cui la testa (CommonController.eseguiPagamento) smista verso
 * l'orchestrazione giusta.
 * Da non confondere con {@link TipoTransazioneCostanti}: quelle sono le descrizioni a
 * DB dei MOVIMENTI (e ne decidono il segno); questi sono i tipi di OPERAZIONE che
 * l'endpoint unico accetta. Un solo pagamento puo' produrre piu' movimenti (il
 * bonifico ne fa due), quindi i due insiemi non coincidono.
 */
public interface TipoPagamentoCostanti {

	String BONIFICO = "BONIFICO";
	String RICARICA = "RICARICA";
	String F24 = "F24";
	String BOLLETTINO = "BOLLETTINO";
	//TODO metodo per RID ancora non implementato
	String RID = "RID";
	//TODO metodo per accredito ancora non implementato
	String ACCREDITO = "ACCREDITO";

	/** Tipi che il DTO puo' portare: la validazione respinge (400) tutto cio' che non e' qui. */
	List<String> TIPI_AMMESSI = List.of(BONIFICO, RICARICA, F24, BOLLETTINO, RID, ACCREDITO);
}
