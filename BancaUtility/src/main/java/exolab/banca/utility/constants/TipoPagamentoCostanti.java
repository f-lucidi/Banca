package exolab.banca.utility.constants;

import java.util.List;

/**
 * Valori ammessi del campo {@code tipo} di
 * {@link exolab.banca.utility.dto.PagamentoRequestDTO}: il DISCRIMINATORE su
 * cui la testa (CommonController.eseguiPagamento) smista verso l'orchestrazione
 * giusta. Da non confondere con {@link TipoTransazioneCostanti}: quelle sono le
 * descrizioni a DB dei MOVIMENTI (e ne decidono il segno); questi sono i tipi
 * di OPERAZIONE che l'endpoint unico accetta. Un solo pagamento puo' produrre
 * piu' movimenti (il bonifico ne fa due), quindi i due insiemi non coincidono.
 */
public interface TipoPagamentoCostanti {

	String BONIFICO = "BONIFICO";
	String RICARICA = "RICARICA";
	String F24 = "F24";
	String BOLLETTINO = "BOLLETTINO";
	/**
	 * RID (addebito diretto/mandato). La SOTTOSCRIZIONE e' la FASE 1: addebita la
	 * PRIMA RATA come un pagamento carta (movimento IN_ELABORAZIONE + OTP via mail),
	 * NON torna ancora il RUM; il mandato nasce solo alla conferma dell'OTP
	 * (confermaPagamentoCarta riconosce il movimento di tipo RID e risponde 201 + RUM).
	 * L'ADDEBITO mensile, col solo RUM, muove i soldi dei giri successivi. Stesso fat
	 * DTO in ingresso; ogni controller fa da guardia sul proprio tipo.
	 */
	String RID_SOTTOSCRIZIONE = "RID_SOTTOSCRIZIONE";
	String RID_ADDEBITO = "RID_ADDEBITO";
	String RID_UPGRADE = "RID_UPGRADE";
	
	// TODO metodo per accredito ancora non implementato
	String ACCREDITO = "ACCREDITO";

	/**
	 * Tipi che il DTO puo' portare: la validazione respinge (400) tutto cio' che
	 * non e' qui.
	 */
	List<String> TIPI_AMMESSI = List.of(BONIFICO, RICARICA, F24, BOLLETTINO, RID_SOTTOSCRIZIONE, RID_ADDEBITO,
			ACCREDITO);
}
