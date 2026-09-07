package exolab.banca.controller.validations;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CredenzialiCarta;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione del pagamento con carta (endpoint esterno).
 *
 * {@link #validaSintattica} controlla la sola FORMA del payload (presenza +
 * regex + importo positivo): ACCUMULA gli errori nella lista e la RITORNA, come
 * tutte le altre *Validation - e' il controller a fare {@code size()} e a
 * lanciare il 400. Il formato si puo' elencare per esteso perche' NON rivela se
 * una carta esiste; la verifica delle CREDENZIALI (cvv/scadenza/nome) e'
 * un'altra cosa e va a parte, con esito OPACO.
 */
public class CartaValidation {
	private static final Logger log = LogManager.getLogger(CartaValidation.class);

	private static final Pattern NUMERO_CARTA = Pattern.compile(RegexCostanti.NUMERO_CARTA);
	private static final Pattern PIN = Pattern.compile(RegexCostanti.PIN);
	private static final Pattern CVV = Pattern.compile(RegexCostanti.CVV);
	private static final Pattern DATA_SCADENZA = Pattern.compile(RegexCostanti.DATA_SCADENZA);
	private static final Pattern NOME = Pattern.compile(RegexCostanti.NOME);
	/**
	 * MM/AAAA della scadenza inviata dal client (stessa forma della regex
	 * DATA_SCADENZA).
	 */
	private static final DateTimeFormatter SCADENZA_MM_AAAA = DateTimeFormatter.ofPattern("MM/yyyy");

	private CartaValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * Validazione STRUTTURALE della creazione carta: sola FORMA del payload, senza
	 * toccare il DB. Un if per campo indipendente (l'else if solo dentro la coppia
	 * presenza -> formato sullo stesso campo), ACCUMULA e ritorna la lista: decide
	 * il controller (400). Il numero carta si assume gia' NORMALIZZATO (sole cifre)
	 * dal controller, quindi qui la regex 13-19 cifre calza. L'intestatario NON e'
	 * nel payload (e' il titolare del conto), quindi non si valida qui.
	 */
	public static List<String> validaSintatticaCreazione(CartaRequestDTO richiestaCartaDTO, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[CartaValidation] validaCreazione - START");
			if (null == richiestaCartaDTO) {
				log.debug("[CartaValidation] validaCreazione - richiesta null: respinta");
				errori.add("Richiesta carta non valorizzata");
				return errori;
			}
			// conto a cui associare la carta: id obbligatorio
			if (null == richiestaCartaDTO.getIdContoCorrente()) {
				errori.add("carta: conto non valorizzato");
			}

			// numero carta: presenza, poi formato (13-19 cifre, gia' senza separatori)
			if (null == richiestaCartaDTO.getNumeroCarta() || richiestaCartaDTO.getNumeroCarta().trim().isEmpty()) {
				errori.add("carta: numero non valorizzato");
			} else if (!NUMERO_CARTA.matcher(richiestaCartaDTO.getNumeroCarta().trim()).matches()) {
				errori.add("carta: numero non valido");
			}
			// pin: presenza, poi formato (5 cifre)
			if (null == richiestaCartaDTO.getPin() || richiestaCartaDTO.getPin().trim().isEmpty()) {
				errori.add("carta: pin non valorizzato");
			} else if (!PIN.matcher(richiestaCartaDTO.getPin().trim()).matches()) {
				errori.add("carta: pin non valido");
			}
			// cvv: presenza, poi formato (3 cifre)
			if (null == richiestaCartaDTO.getCvv() || richiestaCartaDTO.getCvv().trim().isEmpty()) {
				errori.add("carta: cvv non valorizzato");
			} else if (!CVV.matcher(richiestaCartaDTO.getCvv().trim()).matches()) {
				errori.add("carta: cvv non valido");
			}
			// data scadenza: presenza, poi formato (MM/AAAA)
			if (null == richiestaCartaDTO.getDataScadenza() || richiestaCartaDTO.getDataScadenza().trim().isEmpty()) {
				errori.add("carta: data scadenza non valorizzata");
			} else if (!DATA_SCADENZA.matcher(richiestaCartaDTO.getDataScadenza().trim()).matches()) {
				errori.add("carta: data scadenza non valida");
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico durante la validazione della creazione carta", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * Validazione dei soli CAMPI CARTA (presenza + formato): condivisa da chiunque
	 * riceva credenziali carta in ingresso - pagamento con carta e sottoscrizione
	 * mandato. Controlli INDIPENDENTI, un if ciascuno, cosi' chi sbaglia piu' campi
	 * se li vede dire tutti insieme; l'else if solo dentro la coppia presenza ->
	 * formato sullo STESSO campo. ACCUMULA e ritorna la lista: decide il
	 * controller. Assume richiesta NON null: il null del DTO intero lo gestisce il
	 * chiamante, che conosce il nome del suo payload.
	 */
	public static List<String> validaCampiCarta(CredenzialiCarta richiesta, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[CartaValidation] validaCampiCarta - START");
			// numero carta: presenza, poi formato (13-19 cifre)
			if (null == richiesta.getNumeroCarta() || richiesta.getNumeroCarta().trim().isEmpty()) {
				errori.add("carta: numero non valorizzato");
			} else if (!NUMERO_CARTA.matcher(richiesta.getNumeroCarta().trim()).matches()) {
				errori.add("carta: numero non valido");
			}
			// pin: NON piu' verificato per i pagamenti/mandato (la verifica del titolare
			// avviene ora via OTP). Resta solo alla creazione carta (validaSintatticaCreazione).
			// cvv: presenza, poi formato (3 cifre)
			if (null == richiesta.getCvv() || richiesta.getCvv().trim().isEmpty()) {
				errori.add("carta: cvv non valorizzato");
			} else if (!CVV.matcher(richiesta.getCvv().trim()).matches()) {
				errori.add("carta: cvv non valido");
			}
			// data scadenza: presenza, poi formato (MM/AAAA)
			if (null == richiesta.getDataScadenza() || richiesta.getDataScadenza().trim().isEmpty()) {
				errori.add("carta: data scadenza non valorizzata");
			} else if (!DATA_SCADENZA.matcher(richiesta.getDataScadenza().trim()).matches()) {
				errori.add("carta: data scadenza non valida");
			}
			// nome intestatario: presenza, poi formato (lettere, spazi, apostrofo)
			if (null == richiesta.getNomeIntestatario() || richiesta.getNomeIntestatario().trim().isEmpty()) {
				errori.add("carta: nome intestatario non valorizzato");
			} else if (!NOME.matcher(richiesta.getNomeIntestatario().trim()).matches()) {
				errori.add("carta: nome intestatario non valido");
			}
			// cognome intestatario: presenza, poi formato (stessa regex del nome)
			if (null == richiesta.getCognomeIntestatario() || richiesta.getCognomeIntestatario().trim().isEmpty()) {
				errori.add("carta: cognome intestatario non valorizzato");
			} else if (!NOME.matcher(richiesta.getCognomeIntestatario().trim()).matches()) {
				errori.add("carta: cognome intestatario non valido");
			}
		} catch (Exception eccezione) {
			log.error("errore tecnico durante la validazione dei campi carta", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
		return errori;
	}

	/**
	 * Validazione SINTATTICA del pagamento con carta: i campi carta comuni
	 * ({@link #validaCampiCarta}) piu' l'importo, che e' specifico del pagamento
	 * (una tantum, sempre positivo). Il null del DTO intero si intercetta qui -
	 * leggere i getter su null darebbe NPE - con il messaggio proprio di questo
	 * payload.
	 */
	public static List<String> validaSintatticaPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO,
			List<String> errori) throws ValidazioneException {
		try {
			log.debug("[CartaValidation] validaSintattica - START");
			// richiesta null: unico caso che interrompe subito - leggere i getter su null
			// darebbe NPE. In lista, non lancia: il controller la vedra'.
			if (null == richiestaPagamentoCartaDTO) {
				log.debug("[CartaValidation] validaSintattica - richiesta null: respinta");
				errori.add("Richiesta pagamento carta non valorizzata");
				return errori;
			}
			// blocco carta annidato: null-check PRIMA di delegare (validaCampiCarta legge i
			// getter, su carta null darebbe NPE)
			else if (null == richiestaPagamentoCartaDTO.getCarta()) {
				errori.add("carta: dati carta non valorizzati");
			} else {
				validaCampiCarta(richiestaPagamentoCartaDTO.getCarta(), errori);
			}
			// importo: presente e strettamente positivo (il segno lo mette il tipo
			// transazione)
			if (null == richiestaPagamentoCartaDTO.getImporto()) {
				errori.add("carta: importo non valorizzato");
			} else if (richiestaPagamentoCartaDTO.getImporto() <= 0) {
				errori.add("carta: importo deve essere positivo");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaSintattica", eccezione);
		}
	}

	/**
	 * Verifica delle CREDENZIALI della carta: esito OPACO (boolean), da chiamare
	 * DOPO validaSintattica (che gia' garantisce presenza e formato dei campi).
	 * Confronta cvv, scadenza e nome/cognome dell'intestatario con quelli a
	 * DB, piu' la non-scadenza. Ritorna true SOLO se tutto combacia; su QUALSIASI
	 * discrepanza false, senza dire quale - il controller traduce il false
	 * nell'unico messaggio "dati carta non validi", per non fare da oracolo a chi
	 * indovina. Diversa dalle altre *Validation proprio per questo: niente lista,
	 * un solo booleano.
	 *
	 * Confronti: cvv esatto (String, zeri iniziali preservati); nome/cognome
	 * normalizzati (trim + minuscole, accenti NON pieghati: "Jose'" != "José");
	 * scadenza a MESE/ANNO (il DTO non ha il giorno). Il valore del DTO (mai null
	 * dopo la sintattica) sta a sinistra dell'equals, cosi' un campo null a DB e'
	 * un mismatch e non un NPE.
	 */
	public static boolean controlloCredenzialiValide(CredenzialiCarta richiesta, Carta carta)
			throws ValidazioneException {
		try {
			log.debug("[CartaValidation] credenzialiValide - START");
			// cvv: confronto esatto (il pin non si verifica piu': ci pensa l'OTP)
			if (!richiesta.getCvv().trim().equals(carta.getCvv())) {
				return false;
			}
			// nome e cognome dell'intestatario: trim + minuscole per il confronto
			else if (!richiesta.getNomeIntestatario().trim().toLowerCase()
					.equals(carta.getIntestatario().getNome().trim().toLowerCase())) {
				return false;
			} else if (!richiesta.getCognomeIntestatario().trim().toLowerCase()
					.equals(carta.getIntestatario().getCognome().trim().toLowerCase())) {
				return false;
			}
			// scadenza: mese/anno inviato == mese/anno a DB
			YearMonth scadenzaInviata = YearMonth.parse(richiesta.getDataScadenza().trim(), SCADENZA_MM_AAAA);
			YearMonth scadenzaCarta = YearMonth.of(carta.getDataScadenza().getYear(),
					carta.getDataScadenza().getMonthValue());
			if (!scadenzaInviata.equals(scadenzaCarta)) {
				return false;
			}
			// una carta vale fino a FINE del mese di scadenza: scaduta se il mese e'
			// passato
			else if (scadenzaCarta.isBefore(YearMonth.now())) {
				return false;
			}
			return true;
		} catch (Exception eccezione) {
			log.error("errore tecnico durante la verifica delle credenziali della carta", eccezione);
			throw new ValidazioneException("errore inatteso in fase di validazione", eccezione);
		}
	}
}
