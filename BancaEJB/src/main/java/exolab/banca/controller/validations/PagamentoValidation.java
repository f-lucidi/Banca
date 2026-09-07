package exolab.banca.controller.validations;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.GestoreTelefonicoRepository;
import exolab.banca.crud.TaglioRicaricaRepository;
import exolab.banca.model.Conto;
import exolab.banca.model.GestoreTelefonico;
import exolab.banca.model.TaglioRicarica;
import exolab.banca.utility.constants.CodiceRegioneCostanti;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.SezioneF24Costanti;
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
	private static final Pattern CODICE_TRIBUTO = Pattern.compile(RegexCostanti.CODICE_TRIBUTO);
	private static final Pattern RATA_MESE_RIFERIMENTO = Pattern.compile(RegexCostanti.RATA_MESE_RIFERIMENTO);
	private static final Pattern CODICE_IDENTIFICATIVO = Pattern.compile(RegexCostanti.CODICE_IDENTIFICATIVO);
	private static final Pattern CODICE_COMUNE = Pattern.compile(RegexCostanti.CODICE_COMUNE);

	/**
	 * Anno di riferimento F24 piu' vecchio accettato (soglia inferiore di
	 * plausibilita').
	 */
	private static final int ANNO_MINIMO = 1998;

	private PagamentoValidation() {
		// utility class: solo metodi statici
	}

	/**
	 * Validazione SINTATTICA dei campi COMUNI a tutti i tipi di pagamento
	 * (documentati nel DTO grasso): richiesta non nulla, l'IDENTITA' cross-check
	 * ({@code codiceAccount} presenza+formato e {@code emailChiamante} presenza, le
	 * due meta' che {@code identificaChiamante} richiede CONGRUENTI), {@code idConto}
	 * (conto da addebitare), {@code importo} positivo. Estratta qui perche' ogni
	 * {@code validaSintattica*} la ripeteva identica, cambiando solo il prefisso dei
	 * messaggi specifici.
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
			// identita' del chiamante (codice + email): validatore UNICO condiviso, lo stesso
			// che usano letture e CRUD - qui si delega, non si ricopia.
			UtenteValidation.validaSintatticaIdentitaChiamante(richiestaPagamentoDTO.getCodiceAccount(),
					richiestaPagamentoDTO.getEmailChiamante(), errori);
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
			// campi comuni (dto-null, codice+email, idConto, importo) accumulati per primi:
			// se la richiesta e' nulla ci si ferma, i getter specifici darebbero NPE
			if (validaComune(richiestaPagamentoDTO, errori)) {
				return errori;
			} else {
				// inizio validazioni specifiche per Ricarica. Solo PRESENZA del gestore qui:
				// che sia un gestore AMMESSO lo verifica validaSostanzialeRicarica contro il
				// DB (GESTORE_TELEFONICO), come per il resto sintattica vs sostanziale.
				if (null == richiestaPagamentoDTO.getGestore() || richiestaPagamentoDTO.getGestore().trim().isEmpty()) {
					errori.add("ricarica: gestore telefonico non valorizzato");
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
	 * Validazione SOSTANZIALE della ricarica (DB): gestore e importo devono essere fra
	 * quelli AMMESSI a DB - GESTORE_TELEFONICO e TAGLIO_RICARICA - non piu' contro una
	 * whitelist hardcodata. Accumula e ritorna la lista come le altre sostanziali:
	 * decide il controller (400). Da chiamare DOPO la sintattica, che gia' garantisce
	 * gestore e importo presenti e ben formati.
	 *
	 * @throws ValidazioneException
	 */
	public static List<String> validaSostanzialeRicarica(PagamentoRequestDTO richiestaPagamentoDTO,
			SqlSession sqlSession, List<String> errori) throws ValidazioneException {
		try {
			// gestore fra quelli a DB
			List<String> gestoriAmmessi = new ArrayList<>();
			for (GestoreTelefonico gestore : new GestoreTelefonicoRepository().findAll(sqlSession)) {
				gestoriAmmessi.add(gestore.getNome());
			}
			if (!gestoriAmmessi.contains(richiestaPagamentoDTO.getGestore().trim())) {
				errori.add("ricarica: gestore telefonico non valido");
			}
			// importo fra i tagli a DB
			List<Double> importiAmmessi = new ArrayList<>();
			for (TaglioRicarica taglio : new TaglioRicaricaRepository().findAll(sqlSession)) {
				importiAmmessi.add(taglio.getImporto());
			}
			if (!importiAmmessi.contains(richiestaPagamentoDTO.getImporto())) {
				errori.add("ricarica: importo non fra i tagli ammessi");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSostanzialeRicarica");
		}
	}

	/**
	 * ENTRYPOINT della validazione SINTATTICA dell'F24: prima i campi COMUNI
	 * ({@link #validaComune}: email, conto, importo positivo), poi i cinque
	 * specifici del tributo. Come tutte le altre *Validation ACCUMULA nella lista e
	 * la RITORNA - decide il controller (400) - cosi' chi sbaglia piu' campi se li
	 * vede dire tutti insieme. Nessun accesso al DB: e' sola FORMA del payload.
	 *
	 * L'{@code else if} compare solo DENTRO la coppia presenza -> formato sullo
	 * STESSO campo, dove il secondo controllo ha senso solo se il primo e' passato
	 * (un codice assente non ha un formato da validare).
	 *
	 * La SEZIONE e' la DISCRIMINANTE: instrada in linea sul ramo della sezione, che
	 * valida SOLO il codice pertinente (gli eventuali codici delle altre sezioni
	 * non si controllano: se il client li invia per errore vengono ignorati, non
	 * finiscono nella causale, che e' section-aware):
	 * <ul>
	 * <li>ERARIO (ER): {@code codiceIdentificativo} FACOLTATIVO (formato solo se
	 * presente);</li>
	 * <li>REGIONE (RG): {@code codiceRegione} OBBLIGATORIO in whitelist;</li>
	 * <li>ENTE LOCALE (EL): {@code codiceComune} OBBLIGATORIO (formato catastale);
	 * identificativo e regione vuoti.</li>
	 * </ul>
	 * Note: i codici con lettere si normalizzano a MAIUSCOLO prima del match (le
	 * regex accettano solo maiuscole); {@code annoRiferimento} e' plausibile
	 * nell'intervallo [{@link #ANNO_MINIMO} .. annoCorrente+1] (il +1 lascia
	 * disporre un F24 con competenza dell'anno prossimo).
	 */
	public static List<String> validaSintatticaF24(PagamentoRequestDTO richiestaPagamentoDTO, List<String> errori)
			throws ValidazioneException {
		try {
			// campi comuni (dto-null, codice+email, idConto, importo) accumulati per primi:
			// se la richiesta e' nulla ci si ferma, i getter specifici darebbero NPE
			if (validaComune(richiestaPagamentoDTO, errori)) {
				return errori;
			} else {
				// inizio validazioni specifiche per F24
				// codice tributo: presente, poi formato (4 cifre)
				if (null == richiestaPagamentoDTO.getCodiceTributo()
						|| richiestaPagamentoDTO.getCodiceTributo().trim().isEmpty()) {
					errori.add("f24: codice tributo non valorizzato");
				} else if (!CODICE_TRIBUTO.matcher(richiestaPagamentoDTO.getCodiceTributo().trim()).matches()) {
					errori.add("f24: codice tributo non valido");
				}
				// rata/mese di riferimento: presente, poi formato (4 cifre, es. 0101)
				if (null == richiestaPagamentoDTO.getRataMeseRiferimento()
						|| richiestaPagamentoDTO.getRataMeseRiferimento().trim().isEmpty()) {
					errori.add("f24: rata/mese di riferimento non valorizzato");
				} else if (!RATA_MESE_RIFERIMENTO.matcher(richiestaPagamentoDTO.getRataMeseRiferimento().trim())
						.matches()) {
					errori.add("f24: rata/mese di riferimento non valido");
				}
				// anno di riferimento: presente, poi plausibilita' [ANNO_MINIMO ..
				// annoCorrente+1]
				if (null == richiestaPagamentoDTO.getAnnoRiferimento()) {
					errori.add("f24: anno di riferimento non valorizzato");
				} else if (richiestaPagamentoDTO.getAnnoRiferimento() < ANNO_MINIMO
						// qui si calcola l'anno corrente +1, il pagamento deve rientrare massimo entro
						// l'anno successivo al corrente
						|| richiestaPagamentoDTO.getAnnoRiferimento() > Year.now().getValue() + 1) {
					errori.add("f24: anno di riferimento non valido");
				}
				// sezione: DISCRIMINANTE. Presente? poi instrada sul ramo della sezione, che
				// valida il proprio codice
				if (null == richiestaPagamentoDTO.getSezione() || richiestaPagamentoDTO.getSezione().trim().isEmpty()) {
					errori.add("f24: sezione non valorizzata");
				} else if (SezioneF24Costanti.ERARIO.equals(richiestaPagamentoDTO.getSezione().trim())) {
					validaSezioneErario(richiestaPagamentoDTO, errori);
				} else if (SezioneF24Costanti.REGIONE.equals(richiestaPagamentoDTO.getSezione().trim())) {
					validaSezioneRegione(richiestaPagamentoDTO, errori);
				} else if (SezioneF24Costanti.ENTE_LOCALE.equals(richiestaPagamentoDTO.getSezione().trim())) {
					validaSezioneEnteLocale(richiestaPagamentoDTO, errori);
				} else {
					errori.add("f24: sezione non valida");
				}
				return errori;
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSintatticaF24");
		}
	}

	/**
	 * Sezione ERARIO (ER): valida SOLO il {@code codiceIdentificativo}, che e'
	 * FACOLTATIVO (formato controllato solo se valorizzato, normalizzato a
	 * MAIUSCOLO). I codici delle altre sezioni non si controllano: se il client li
	 * invia per errore vengono ignorati (non finiscono nella causale, che e'
	 * section-aware).
	 */
	private static void validaSezioneErario(PagamentoRequestDTO pagamentoDto, List<String> errori) {
		if (pagamentoDto.getCodiceIdentificativo() != null && !pagamentoDto.getCodiceIdentificativo().trim().isEmpty()
				&& !CODICE_IDENTIFICATIVO.matcher(pagamentoDto.getCodiceIdentificativo().trim().toUpperCase())
						.matches()) {
			errori.add("f24: codice identificativo non valido");
		}
	}

	/**
	 * Sezione REGIONE (RG): {@code codiceRegione} OBBLIGATORIO e in whitelist
	 * ({@link CodiceRegioneCostanti}). Gli altri codici non si controllano (vedi
	 * {@link #validaSezioneErario}).
	 */
	private static void validaSezioneRegione(PagamentoRequestDTO pagamentoDto, List<String> errori) {
		if (null == pagamentoDto.getCodiceRegione() || pagamentoDto.getCodiceRegione().trim().isEmpty()) {
			errori.add("f24: codice regione non valorizzato");
		} else if (!CodiceRegioneCostanti.CODICI_REGIONE_AMMESSI.contains(pagamentoDto.getCodiceRegione().trim())) {
			errori.add("f24: codice regione non valido");
		}
	}

	/**
	 * Sezione ENTE LOCALE (EL): {@code codiceComune} OBBLIGATORIO e in formato
	 * catastale ({@link RegexCostanti#CODICE_COMUNE}, normalizzato a MAIUSCOLO).
	 * Gli altri codici non si controllano (vedi {@link #validaSezioneErario}).
	 */
	private static void validaSezioneEnteLocale(PagamentoRequestDTO pagamentoDto, List<String> errori) {
		if (null == pagamentoDto.getCodiceComune() || pagamentoDto.getCodiceComune().trim().isEmpty()) {
			errori.add("f24: codice comune non valorizzato");
		} else if (!CODICE_COMUNE.matcher(pagamentoDto.getCodiceComune().trim().toUpperCase()).matches()) {
			errori.add("f24: codice comune non valido");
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
			// campi comuni (dto-null, codice+email, idConto, importo) accumulati per primi:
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

	/**
	 * Validazione SOSTANZIALE dell'F24: sul Conto GIA' LETTO dal controller verifica la
	 * sola CAPIENZA (saldo &gt;= importo). L'F24 e' un addebito a una gamba sola, quindi
	 * niente non-uguaglianza (regola del bonifico, che ha due conti); l'OPERATIVITA' del
	 * conto la controlla a parte {@code ContoValidation.validaContoAttivo} (409), come
	 * nel bonifico dove capienza (400) e operativita' (409) restano separate per status.
	 * Non lancia: accumula e ritorna la lista, decide il controller (400). L'ESISTENZA
	 * del conto e l'AUTORIZZAZIONE le ha gia' garantite il controller a monte
	 * (caricaPerId -> 404, identificaEAutorizzaSulConto -> 403).
	 *
	 * @throws ValidazioneException
	 */
	public static List<String> validaSostanzialeF24(Conto contoMittente, Double importo, List<String> errori)
			throws ValidazioneException {
		try {
			// capienza (merito): saldo del conto >= importo
			if (contoMittente.getSaldo() < importo) {
				errori.add("f24: saldo insufficiente per eseguire il pagamento");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico inatteso in validazioneSostanzialeF24");
		}
	}
}
