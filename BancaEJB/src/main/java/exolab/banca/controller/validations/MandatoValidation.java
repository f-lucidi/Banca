package exolab.banca.controller.validations;

import java.util.List;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.TipoPagamentoCostanti;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione del mandato (endpoint esterno), gemella di
 * {@link CartaValidation}.
 *
 * Da quando RID e' entrato nel sistema dei pagamenti, l'input e' il fat DTO
 * {@link PagamentoRequestDTO} (non piu' due DTO dedicati). Il campo
 * {@code tipo} distingue le due operazioni: {@link #validaSottoscrizione}
 * pretende RID_SOTTOSCRIZIONE, {@link #validaSintatticaAddebito} pretende
 * RID_ADDEBITO - la guardia sul tipo e' qui, cosi' un payload arrivato
 * all'endpoint sbagliato viene respinto (400).
 *
 * validaSottoscrizione controlla i campi carta comuni (delegati a
 * {@link CartaValidation#validaCampiCarta}, riuso via CredenzialiCarta) piu'
 * l'importo (che per il RID e' la rata MENSILE). validaSintatticaAddebito
 * controlla il solo RUM (tipo + presenza + formato). Entrambe ACCUMULANO gli
 * errori in lista e la RITORNANO: decide il controller (400).
 *
 * La verifica delle CREDENZIALI vere (pin/cvv/scadenza vs DB) NON sta qui: la
 * fa il controller con {@link CartaValidation#controlloCredenzialiValide} dopo
 * aver letto la carta, come per il pagamento con carta.
 */
public class MandatoValidation {
	private static final Logger log = LogManager.getLogger(MandatoValidation.class);

	private static final Pattern RUM = Pattern.compile(RegexCostanti.RUM);

	private MandatoValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * Validazione SINTATTICA della sottoscrizione: guardia sul tipo
	 * (RID_SOTTOSCRIZIONE), campi carta comuni
	 * ({@link CartaValidation#validaCampiCarta}) e importo, che per il RID e' la
	 * rata mensile (fisso, positivo). Il null del DTO intero si intercetta qui.
	 * Nessun controllo credenziali: solo forma.
	 */
	public static List<String> validaSintatticaSottoscrizione(PagamentoRequestDTO richiestaDTO, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[MandatoValidation] validaSottoscrizione - START");
			if (null == richiestaDTO) {
				log.debug("[MandatoValidation] validaSottoscrizione - richiesta null: respinta");
				errori.add("Richiesta mandato non valorizzata");
				return errori;
			}
			// guardia sul tipo: l'endpoint di sottoscrizione accetta solo
			// RID_SOTTOSCRIZIONE
			if (!TipoPagamentoCostanti.RID_SOTTOSCRIZIONE.equals(richiestaDTO.getTipo())) {
				errori.add("mandato: tipo operazione non valido per la sottoscrizione");
			}
			// campi carta comuni (riuso di CartaValidation via CredenzialiCarta): le
			// credenziali sono nel blocco annidato carta, null-check prima di delegare
			if (null == richiestaDTO.getCarta()) {
				errori.add("mandato: dati carta non valorizzati");
			} else {
				CartaValidation.validaCampiCarta(richiestaDTO.getCarta(), errori);
			}
			// importo (campo comune): per il RID e' la rata mensile, presente e positiva
			if (null == richiestaDTO.getImporto()) {
				errori.add("mandato: importo mensile non valorizzato");
			} else if (richiestaDTO.getImporto() <= 0) {
				errori.add("mandato: importo mensile deve essere positivo");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaSottoscrizione");
		}
	}

	/**
	 * Validazione della richiesta di ADDEBITO: guardia sul tipo (RID_ADDEBITO) e
	 * presenza + formato del RUM (contro {@link RegexCostanti#RUM}, stessa sorgente
	 * del generatore). Il client manda SOLO il RUM: nessun altro campo da validare.
	 * ACCUMULA gli errori e ritorna la lista.
	 */
	public static List<String> validaSintatticaAddebito(PagamentoRequestDTO richiestaDTO, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[MandatoValidation] validaSintatticaAddebito - START");
			if (null == richiestaDTO) {
				log.debug("[MandatoValidation] validaSintatticaAddebito - richiesta null: respinta");
				errori.add("Richiesta addebito non valorizzata");
				return errori;
			} else {
				// guardia sul tipo: l'endpoint di addebito accetta solo RID_ADDEBITO
				if (!TipoPagamentoCostanti.RID_ADDEBITO.equals(richiestaDTO.getTipo())) {
					errori.add("addebito: tipo operazione non valido per l'addebito");
				}
				// RUM: presenza, poi FORMATO contro il contratto centralizzato
				// (RegexCostanti.RUM, stessa sorgente di generaRum). Un RUM malformato viene
				// respinto qui con 400, PRIMA del giro a DB.
				if (null == richiestaDTO.getRum() || richiestaDTO.getRum().trim().isEmpty()) {
					errori.add("addebito: RUM non valorizzato");
				} else if (!RUM.matcher(richiestaDTO.getRum().trim()).matches()) {
					errori.add("addebito: RUM in formato non valido");
				}
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaSintatticaAddebito");
		}
		return errori;
	}

	/**
	 * Validazione della REVOCA (aggiornamento di stato): il client manda SOLO il
	 * RUM (gia' nel fat DTO), quindi qui si controlla presenza + FORMATO del RUM
	 * contro il contratto centralizzato ({@link RegexCostanti#RUM}, stessa sorgente
	 * del generatore). Lo stato di destinazione NON arriva dal client: e' fisso
	 * (REVOCATO), deciso dal backend. Un RUM malformato viene respinto qui con 400,
	 * PRIMA del giro a DB. ACCUMULA gli errori e ritorna la lista: decide il
	 * controller con size().
	 */
	public static List<String> validaAggiornamentoStato(PagamentoRequestDTO richiestaDTO, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[MandatoValidation] validaAggiornamentoStato - START");
			if (null == richiestaDTO) {
				log.debug("[MandatoValidation] validaAggiornamentoStato - richiesta null: respinta");
				errori.add("Richiesta aggiornamento stato mandato non valorizzata");
				return errori;
			} else {
				// RUM: presenza, poi FORMATO contro il contratto centralizzato
				if (null == richiestaDTO.getRum() || richiestaDTO.getRum().trim().isEmpty()) {
					errori.add("aggiornamento stato mandato: RUM non valorizzato");
				} else if (!RUM.matcher(richiestaDTO.getRum().trim()).matches()) {
					errori.add("aggiornamento stato mandato: RUM in formato non valido");
				}
				return errori;
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaAggiornamentoStato");
		}
	}
}
