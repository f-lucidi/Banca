package exolab.banca.controller.validations;

import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Conto;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Validazione della richiesta di Bonifico, in DUE entrypoint sullo stesso
 * stile: {@link #validaSintatticaBonifico} (forma: mittente, IBAN destinatario,
 * importo positivo, causale) e {@link #validaSostanzialeBonifico} (le regole
 * che hanno bisogno del DB: esistenza dei due conti, mittente != destinatario,
 * capienza del saldo). Entrambe ACCUMULANO gli errori nella lista e la
 * RITORNANO, come tutte le altre *Validation: e' il controller a fare
 * {@code size()}/{@code isEmpty()} e a decidere se e cosa lanciare (il 400).
 *
 * L'ORDINE non e' negoziabile: la sostanziale legge i due Conto da DB (il DTO
 * porta il mittente per id e il destinatario per IBAN, chiavi diverse che solo
 * il DB riconcilia), quindi gira solo DOPO che la sintattica ha garantito che
 * l'id ci sia e l'IBAN sia ben formato. La SqlSession arriva come parametro
 * dalla testa.
 *
 * CAPIENZA e NON-UGUAGLIANZA vivono INSIEME dentro validaSostanzialeBonifico,
 * con un solo read del mittente: entrambe accumulano, non lanciano - il saldo
 * insufficiente non e' piu' un 409 dedicato ma un errore accumulato come gli
 * altri. L'ESISTENZA dei conti si verifica li': findById/findByIban
 * lancerebbero un 404, ma per un dato sbagliato nel CORPO della richiesta la
 * risposta giusta e' 400, quindi l'EntitaNonTrovataException viene catturata e
 * tradotta in errore accumulato.
 */
public class PagamentoValidation {
	private static final Logger log = LogManager.getLogger(PagamentoValidation.class);
	private static final Pattern IBAN = Pattern.compile(RegexCostanti.IBAN);

	private PagamentoValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * ENTRYPOINT della validazione SINTATTICA del bonifico: sola FORMA del payload
	 * - presenza del conto mittente, IBAN destinatario presente e ben formato,
	 * importo positivo, causale - senza toccare il DB. Quattro controlli
	 * indipendenti, un if ciascuno, cosi' chi sbaglia piu' campi se li vede dire
	 * tutti insieme. Accumula e ritorna la lista: decide il controller (400).
	 */
	public static List<String> validaSintatticaBonifico(PagamentoRequestDTO richiestaPagamentoDTO, List<String> errori)
			throws BusinessException {
		// richiesta null: unico caso che interrompe subito - leggere i getter su null
		// darebbe NPE. In lista, non lancia: il controller la vedra'
		if (null == richiestaPagamentoDTO) {
			log.debug("[PagamentoValidation] validaSintatticaBonifico - richiesta null: respinta");
			errori.add("Richiesta bonifico non valorizzata");
			return errori;
		}
		if (null == richiestaPagamentoDTO.getEmailChiamante()
				|| richiestaPagamentoDTO.getEmailChiamante().trim().isEmpty()) {
			log.debug("[PagamentoValidation]: validaSintatticaBonifico - email non valorizzata");
			errori.add("identifica: email non valorizzata");
		}
		// QUATTRO controlli INDIPENDENTI, un if ciascuno: chi sbaglia mittente, iban e
		// causale se li deve vedere dire tutti e tre insieme. L'else if compare solo
		// DENTRO una coppia presenza -> formato sullo STESSO campo, dove il secondo
		// controllo ha senso solo se il primo e' passato (un iban assente non ha un
		// formato da validare).
		// conto mittente: solo presenza dell'id (l'esistenza la verifica il DB sotto)
		if (null == richiestaPagamentoDTO.getIdConto()) {
			errori.add("bonifico: conto mittente non valorizzato");
		}
		// iban destinatario: prima presenza, poi formato (stessa regex del conto)
		if (null == richiestaPagamentoDTO.getIbanDestinatario()
				|| richiestaPagamentoDTO.getIbanDestinatario().trim().isEmpty()) {
			errori.add("bonifico: iban destinatario non valorizzato");
		} else if (!IBAN.matcher(richiestaPagamentoDTO.getIbanDestinatario().trim()).matches()) {
			errori.add("bonifico: iban destinatario non valido");
		}
		// importo: presente e strettamente positivo (il segno lo decide il tipo
		// transazione)
		if (null == richiestaPagamentoDTO.getImporto()) {
			errori.add("bonifico: importo non valorizzato");
		} else if (richiestaPagamentoDTO.getImporto() <= 0) {
			errori.add("bonifico: importo deve essere positivo");
		}
		// causale: obbligatoria (un bonifico dice sempre perche')
		if (null == richiestaPagamentoDTO.getCausale() || richiestaPagamentoDTO.getCausale().trim().isEmpty()) {
			errori.add("bonifico: causale non valorizzata");
		}
		return errori;
	}

	/**
	 * ENTRYPOINT della validazione SOSTANZIALE del bonifico: sui due Conto GIA'
	 * LETTI dal controller verifica, accumulando nella lista, che mittente e
	 * destinatario siano DIVERSI e che il saldo del mittente copra l'importo
	 * (capienza). Non lancia: accumula e ritorna la lista, decide il controller
	 * (400). L'ESISTENZA dei conti e l'AUTORIZZAZIONE le ha gia' garantite il
	 * controller a monte (caricaPer* -> 404, autorizzaChiamante -> 403): qui i
	 * conti sono entity certe, niente DB e niente eccezioni da incartare.
	 */
	public static List<String> validaSostanzialeBonifico(Conto contoMittente, Conto contoDestinatario, Double importo,
			List<String> errori) {
		// non-uguaglianza
		if (contoMittente.getId().equals(contoDestinatario.getId())) {
			errori.add("bonifico: mittente e destinatario coincidono");
		}
		// capienza (merito): saldo del mittente >= importo
		else if (contoMittente.getSaldo() < importo) {
			errori.add("bonifico: saldo insufficiente per eseguire il bonifico");
		}
		return errori;
	}
}
