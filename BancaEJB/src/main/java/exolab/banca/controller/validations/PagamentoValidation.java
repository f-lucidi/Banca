package exolab.banca.controller.validations;

import java.util.List;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Conto;
import exolab.banca.utility.constants.GestoreCostanti;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.ValidazioneException;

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
	private static final Pattern NUMERO_TELEFONO = Pattern.compile(RegexCostanti.NUMERO_TELEFONO);

	private PagamentoValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * Validazione SINTATTICA dei campi COMUNI a tutti i tipi di pagamento
	 * (documentati nel DTO grasso): richiesta non nulla, {@code emailChiamante},
	 * {@code idConto} (conto da addebitare), {@code importo} positivo. Estratta qui
	 * perche' ogni {@code validaSintattica*} la ripeteva identica, cambiando solo
	 * il prefisso dei messaggi specifici.
	 *
	 * ACCUMULA nella stessa lista e NON lancia: la chiama come PRIMA riga ogni
	 * validazione di tipo, cosi' un errore su un campo comune E uno su un campo
	 * specifico si vedono INSIEME (la filosofia "tutti gli errori in una volta" non
	 * si spezza sul confine comune/specifico). Ritorna {@code true} se la richiesta
	 * e' nulla: in quel caso i getter specifici darebbero NPE, quindi il chiamante
	 * deve fermarsi qui.
	 * 
	 * @throws ValidazioneException
	 */
	public static boolean validaComune(PagamentoRequestDTO richiestaPagamentoDTO, List<String> errori)
			throws ValidazioneException {
		try {
			// richiesta null: unico caso che interrompe subito - leggere i getter su null
			// darebbe NPE. In lista, non lancia: il controller la vedra'
			if (null == richiestaPagamentoDTO) {
				log.debug("[PagamentoValidation] validaComune - richiesta null: respinta");
				errori.add("Richiesta pagamento non valorizzata");
				return true;
			}
			if (null == richiestaPagamentoDTO.getEmailChiamante()
					|| richiestaPagamentoDTO.getEmailChiamante().trim().isEmpty()) {
				log.debug("[PagamentoValidation]: validaComune - email non valorizzata");
				errori.add("identifica: email non valorizzata");
			}
			if (null == richiestaPagamentoDTO.getIdConto()) {
				errori.add("pagamento: conto mittente non valorizzato");
			}
			// importo: presente e strettamente positivo (il segno lo decide il tipo
			// transazione)
			if (null == richiestaPagamentoDTO.getImporto()) {
				errori.add("pagamento: importo non valorizzato");
			} else if (richiestaPagamentoDTO.getImporto() <= 0) {
				errori.add("pagamento: importo deve essere positivo");
			}
			return false;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaComune");
		}
	}

	public static List<String> validaSintatticaRicarica(PagamentoRequestDTO richiestaPagamentoDTO, List<String> errori)
			throws ValidazioneException {
		try {
			// campi comuni (dto-null, email, idConto, importo) accumulati per primi:
			// se la richiesta e' nulla ci si ferma, i getter specifici darebbero NPE
			if (validaComune(richiestaPagamentoDTO, errori)) {
				return errori;
			} else {
				// inizio validazioni specifiche per Ricarica
				if (null == richiestaPagamentoDTO.getGestore() || richiestaPagamentoDTO.getGestore().trim().isEmpty()) {
					errori.add("ricarica: gestore telefonico non valorizzato");
				} else if (!GestoreCostanti.GESTORI_AMMESSI.contains(richiestaPagamentoDTO.getGestore().trim())) {
					errori.add("ricarica: gestore telefonico non valido");
				}
				if (null == richiestaPagamentoDTO.getNumeroDestinatario()) {
					errori.add("ricarica: numero telefonico destinatario non valorizzato");
				} else if (!NUMERO_TELEFONO.matcher(richiestaPagamentoDTO.getNumeroDestinatario().trim()).matches()) {
					errori.add("ricarica: numero telefonico destinatario non valido");
				}
				// causale: obbligatoria (un bonifico dice sempre perche')
				if (null == richiestaPagamentoDTO.getCausale() || richiestaPagamentoDTO.getCausale().trim().isEmpty()) {
					errori.add("ricarica: causale non valorizzata");
				}
				return errori;
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSintatticaRicarica");
		}
	}

	/**
	 * ENTRYPOINT della validazione SINTATTICA del bonifico: sola FORMA del payload
	 * - presenza del conto mittente, IBAN destinatario presente e ben formato,
	 * importo positivo, causale - senza toccare il DB. Quattro controlli
	 * indipendenti, un if ciascuno, cosi' chi sbaglia piu' campi se li vede dire
	 * tutti insieme. Accumula e ritorna la lista: decide il controller (400).
	 */
	public static List<String> validaSintatticaBonifico(PagamentoRequestDTO richiestaPagamentoDTO, List<String> errori)
			throws ValidazioneException {
		try {
			// campi comuni (dto-null, email, idConto, importo) accumulati per primi:
			// se la richiesta e' nulla ci si ferma, i getter specifici darebbero NPE
			if (validaComune(richiestaPagamentoDTO, errori)) {
				return errori;
			} else {
				// controlli specifici INDIPENDENTI, un if ciascuno: chi sbaglia iban e causale
				// se li deve vedere dire entrambi insieme. L'else if compare solo DENTRO una
				// coppia presenza -> formato sullo STESSO campo, dove il secondo controllo ha
				// senso solo se il primo e' passato (un iban assente non ha un formato da
				// validare).
				// iban destinatario: prima presenza, poi formato (stessa regex del conto)
				if (null == richiestaPagamentoDTO.getIbanDestinatario()
						|| richiestaPagamentoDTO.getIbanDestinatario().trim().isEmpty()) {
					errori.add("bonifico: iban destinatario non valorizzato");
				} else if (!IBAN.matcher(richiestaPagamentoDTO.getIbanDestinatario().trim()).matches()) {
					errori.add("bonifico: iban destinatario non valido");
				}
				// causale: obbligatoria (un bonifico dice sempre perche')
				if (null == richiestaPagamentoDTO.getCausale() || richiestaPagamentoDTO.getCausale().trim().isEmpty()) {
					errori.add("bonifico: causale non valorizzata");
				}
				return errori;
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSintatticaBonifico");
		}
	}

	/**
	 * ENTRYPOINT della validazione SOSTANZIALE del bonifico: sui due Conto GIA'
	 * LETTI dal controller verifica, accumulando nella lista, che mittente e
	 * destinatario siano DIVERSI e che il saldo del mittente copra l'importo
	 * (capienza). Non lancia: accumula e ritorna la lista, decide il controller
	 * (400). L'ESISTENZA dei conti e l'AUTORIZZAZIONE le ha gia' garantite il
	 * controller a monte (caricaPer* -> 404, autorizzaChiamante -> 403): qui i
	 * conti sono entity certe, niente DB e niente eccezioni da incartare.
	 * 
	 * @throws ValidazioneException
	 */
	public static List<String> validaSostanzialeBonifico(Conto contoMittente, Conto contoDestinatario, Double importo,
			List<String> errori) throws ValidazioneException {
		try {
			// non-uguaglianza
			if (contoMittente.getId().equals(contoDestinatario.getId())) {
				errori.add("bonifico: mittente e destinatario coincidono");
			}
			// capienza (merito): saldo del mittente >= importo
			else if (contoMittente.getSaldo() < importo) {
				errori.add("bonifico: saldo insufficiente per eseguire il bonifico");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSostanzialeBonifico");
		}
	}
}
