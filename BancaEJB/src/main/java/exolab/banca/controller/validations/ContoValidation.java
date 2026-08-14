package exolab.banca.controller.validations;

import java.util.List;
import java.util.regex.Pattern;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.UtenteRepository;
import exolab.banca.model.Conto;
import exolab.banca.model.Utente;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.StatoCostanti;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione della richiesta di Conto. Schema di Libreria:
 * <ul>
 * <li>{@link #validaConto} - CREATE: campi comuni (iban formato, idUtente);</li>
 * <li>{@link #validaContoUpdate} - UPDATE: id obbligatorio + campi comuni;</li>
 * <li>{@link #validaSostanziale} - esistenza a DB di utente (obbligatorio) e
 * carta (solo se valorizzata).</li>
 * </ul>
 * Il saldo NON si valida (lo gestisce il server).
 *
 * Le validazioni ad ACCUMULO RICEVONO dal chiamante la lista degli errori gia'
 * inizializzata, vi ACCUMULANO dentro e in fondo al metodo LANCIANO da sole: il
 * controller non fa nessun {@code isEmpty()}. Fa eccezione {@link #validaContoAttivo},
 * che e' una GUARDIA fail-fast: non riceve la lista e lancia sul solo stato del conto
 * (vedi il suo javadoc). Cambia solo la NATURA dell'errore, che dipende da cosa si sta
 * valutando:
 * <ul>
 * <li>le tre validazioni della RICHIESTA ({@link #validaConto},
 * {@link #validaContoUpdate}, {@link #validaSostanziale}) lanciano
 * {@link ValidazioneException} -> 400: i dati mandati sono sbagliati;</li>
 * <li>quelle sull'OPERATIVITA' ({@link #validaContoAttivo},
 * {@link #validaContiAttivi}) lanciano VIOLAZIONE_VINCOLO -> 409: i dati vanno
 * benissimo, e' lo stato del conto a non permettere l'operazione.</li>
 * </ul>
 *
 * Il throw sta SEMPRE in fondo al metodo, sugli errori completi, mai al primo
 * campo sbagliato: chi sbaglia iban e idUtente deve vederseli dire entrambi
 * insieme.
 */
public class ContoValidation {
	private static final Logger log = LogManager.getLogger(ContoValidation.class);

	private static final Pattern IBAN = Pattern.compile(RegexCostanti.IBAN);

	private ContoValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: campi comuni. Accumula tutto e lancia una sola volta, in fondo. */
	public static void validaConto(ContoRequestDTO richiestaContoDTO, List<String> errori) throws ValidazioneException {
		if (null == richiestaContoDTO) {
			log.debug("[ContoValidation] validaConto - richiesta null: respinta");
			errori.add("Richiesta conto non valorizzata");
		} else {
			// niente id: in creazione lo genera il DB
			validaDatiConto(richiestaContoDTO, errori);
		}
		if (!errori.isEmpty()) {
			log.debug("[ContoValidation] validaConto - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/** UPDATE: id obbligatorio + campi comuni. */
	public static void validaContoUpdate(ContoRequestDTO richiestaContoDTO, List<String> errori)
			throws ValidazioneException {
		if (null == richiestaContoDTO) {
			log.debug("[ContoValidation] validaContoUpdate - richiesta null: respinta");
			errori.add("Richiesta conto non valorizzata");
		} else {
			// id: obbligatorio SOLO qui, in aggiornamento (in create lo genera il DB)
			if (null == richiestaContoDTO.getId()) {
				errori.add("conto: id non valorizzato");
			}
			validaDatiConto(richiestaContoDTO, errori);
		}
		if (!errori.isEmpty()) {
			log.debug("[ContoValidation] validaContoUpdate - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/**
	 * Dati identificativi del conto, comuni a CREATE e UPDATE: iban (presenza +
	 * formato) e idUtente. ACCUMULA nella lista ricevuta, NON lancia: il throw
	 * appartiene ai due punti d'ingresso pubblici, che aggiungono ciascuno i propri
	 * controlli specifici (l'id in update) prima di lanciare una volta sola. Chiamato
	 * con richiesta gia' verificata non nulla dai due chiamanti.
	 */
	private static void validaDatiConto(ContoRequestDTO richiestaContoDTO, List<String> errori) {
		// VUOTO = ASSENTE sui campi testuali: una form web manda "" per un campo non
		// compilato, non null, quindi il solo controllo su null lo lascerebbe passare.
		// Un iban vuoto finirebbe all'INSERT, dove Oracle converte la stringa vuota in
		// NULL e la colonna NOT NULL risponde ORA-01400: un 409 di violazione vincolo al
		// posto di un 400 che dice quale campo manca.
		// iban: prima presenza, poi formato
		if (null == richiestaContoDTO.getIban() || richiestaContoDTO.getIban().trim().isEmpty()) {
			errori.add("conto: iban non valorizzato");
		} else if (!IBAN.matcher(richiestaContoDTO.getIban()).matches()) {
			errori.add("conto: iban in formato non valido");
		}
		// idUtente e' obbligatorio (FK NOT NULL); idCarta e' opzionale
		if (null == richiestaContoDTO.getIdUtente()) {
			errori.add("conto: idUtente non valorizzato");
		}
	}

	/**
	 * OPERATIVITA' di UN conto (merito): un conto DISATTIVATO non si muove. La
	 * chiamano il versamento (sul conto bersaglio) e lo storno (sul conto del
	 * movimento), che un conto solo ce l'hanno; il bonifico ne ha due e usa
	 * {@link #validaContiAttivi}.
	 *
	 * La chiamano le orchestrazioni sui Movimenti, sul conto GIA' RILETTO da DB:
	 * come validaCongruenza per l'utente, e' una condizione di merito sull'entity e
	 * non sulla forma della richiesta - per questo prende il Conto e non il DTO.
	 *
	 * GUARDIA FAIL-FAST: non accumula come le validazioni di richiesta, non riceve la
	 * lista degli errori e lancia da se' sul solo stato del conto, con
	 * TipoErrore.VIOLAZIONE_VINCOLO (409), non VALIDAZIONE (400): la richiesta e'
	 * ben formata e il chiamante e' autorizzato, e' lo STATO della risorsa a
	 * rendere l'operazione impossibile. 409 e non 403 perche' il conto puo'
	 * benissimo essere del chiamante e l'autorizzazione essere a posto.
	 *
	 * E' il blocco VERO della disattivazione: nascondere il conto dalla lista
	 * (filtro in ContoController.getAllConti) e' cosmetica, perche' chi ne conosce
	 * l'id - il titolare lo conosce sempre - potrebbe chiamare l'operazione lo
	 * stesso.
	 */
	public static void validaContoAttivo(Conto conto) throws ValidazioneException {
		// GUARDIA BLOCCANTE, non validazione ad accumulo: non riceve la lista degli
		// errori e lancia sul PROPRIO controllo, mai su errori altrui. Lo stato del
		// conto e' una precondizione dell'operazione - va verificata PRIMA del merito
		// (capienza), e se il conto e' spento non ha senso continuare. Agganciarla alla
		// lista condivisa la renderebbe dipendente dagli errori di merito accumulati da
		// altri validatori, tradendone la natura di guardia.
		//
		// conto o stato non valorizzati -> trattato come ATTIVO: ID_STATO e' NOT NULL
		// sul DB, quindi un null qui e' un difetto di mappatura (una select che non
		// joina STATO) e non deve bloccare un'operazione su un conto buono
		if (null != conto && null != conto.getStato() && StatoCostanti.DISATTIVATO.equals(conto.getStato().getId())) {
			log.debug("[ContoValidation] validaContoAttivo - conto {} disattivato: respinto", conto.getId());
			throw new ValidazioneException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Il conto " + conto.getIban() + " e' disattivato");
		}
	}

	/**
	 * OPERATIVITA' di DUE conti insieme, per il BONIFICO: mittente e destinatario
	 * devono essere entrambi attivi.
	 *
	 * Esiste per non perdere l'ACCUMULO. Valutando un conto alla volta e lanciando
	 * subito, il primo conto chiuso nasconderebbe l'altro: l'utente chiude un
	 * problema, riprova, e scopre il secondo. Qui i due conti si valutano entrambi
	 * e nella lista finiscono tutti e due gli IBAN in una volta sola.
	 *
	 * ACCUMULA e RITORNA, NON lancia: a differenza di {@link #validaContoAttivo}
	 * (throw diretto), qui il throw appartiene al controller del bonifico, che
	 * raccoglie gli errori delle validazioni sorelle
	 * ({@code verificaTitolareOOperatore}, {@code validaSostanzialeBonifico}) e
	 * lancia una volta sola.
	 *
	 * DUE parametri espliciti e non {@code Conto...} varargs: il varargs
	 * obbligherebbe la lista errori a stare come PRIMO parametro (in Java i varargs
	 * chiudono la firma), rompendo la convenzione di tutte le altre validazioni, e
	 * renderebbe legale una chiamata a ZERO conti - che compila senza un warning e
	 * non valida niente. I conti da controllare insieme sono due, e la firma lo
	 * dice.
	 * 
	 * @throws ValidazioneException
	 */
	public static List<String> validaContiAttivi(Conto contoMittente, Conto contoDestinatario, List<String> errori)
			throws ValidazioneException {
		try {
			// conto o stato non valorizzati -> trattato come ATTIVO: ID_STATO e' NOT NULL
			// sul DB, quindi un null qui e' un difetto di mappatura (una select che non
			// joina STATO) e non deve bloccare un'operazione su un conto buono. Ogni conto
			// si valuta da solo: cosi' un null del mittente non fa esplodere il controllo
			// sul destinatario (era il bug della vecchia guardia con && a precedenza su
			// ||).
			if (null != contoMittente && null != contoMittente.getStato()
					&& StatoCostanti.DISATTIVATO.equals(contoMittente.getStato().getId())) {
				log.debug("[ContoValidation] validaContiAttivi - conto {} disattivato: respinto",
						contoMittente.getId());
				errori.add("Il conto " + contoMittente.getIban() + " e' disattivato");
			}
			if (null != contoDestinatario && null != contoDestinatario.getStato()
					&& StatoCostanti.DISATTIVATO.equals(contoDestinatario.getStato().getId())) {
				log.debug("[ContoValidation] validaContiAttivi - conto {} disattivato: respinto",
						contoDestinatario.getId());
				errori.add("Il conto " + contoDestinatario.getIban() + " e' disattivato");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaContiAttivi");
		}
	}

	/**
	 * VISIBILITA' al CLIENTE: il conto e' suo ED e' attivo. Le due condizioni vanno
	 * sempre insieme - un conto che il cliente non puo' vedere non deve mostrargli
	 * nemmeno i movimenti - e per questo stanno qui e non nei controller.
	 *
	 * La usano {@code ContoController.getAllConti} per scremare i conti e
	 * {@code MovimentoController.getAllMovimenti} per scremare i movimenti
	 * (passando il conto del movimento). Prima ognuno se la riscriveva: due copie
	 * che gia' divergevano sul controllo del titolare null.
	 *
	 * FILTRO, non regola che nega: ritorna un booleano e non lancia, perche' serve
	 * a decidere cosa mostrare. Il blocco VERO delle operazioni resta
	 * {@link #validaContoAttivo}, che invece lancia - nascondere un conto dalla
	 * lista e' cosmetica, dato che chi ne conosce l'id potrebbe chiamarci sopra lo
	 * stesso.
	 *
	 * Conto, titolare o chiamante non valorizzati -> NON visibile: in un filtro il
	 * dato incerto si esclude, non si concede.
	 */
	public static boolean isVisibileAlCliente(ContoResponseDTO conto, Integer idChiamante) {
		boolean visibile = null == conto || null == conto.getUtente() || null == idChiamante ? false
				: (null == conto.getStato() || !StatoCostanti.DISATTIVATO.equals(conto.getStato().getId()))
						&& idChiamante.equals(conto.getUtente().getId());
		log.debug("[ContoValidation] isVisibileAlCliente - visibile={}", visibile);
		return visibile;
	}

	/**
	 * Validazione sostanziale (DB): esistenza di utente (obbligatorio) e carta (se
	 * valorizzata), piu' OPERATIVITA' del titolare.
	 *
	 * Il titolare non deve solo esistere: deve essere ATTIVO. Senza questo
	 * controllo resterebbe aperta una falla nella cascata di
	 * {@code CommonController.disattivaUtente}: quella spegne i conti ESISTENTI
	 * nell'istante in cui l'utente viene disattivato, ma un conto aperto DOPO
	 * nascerebbe attivo (ID_STATO ha DEFAULT 1 sul DB) sotto un utente disattivato
	 * - e ci si potrebbe bonificare sopra, che e' esattamente cio' che la cascata
	 * vuole impedire.
	 */
	public static void validaSostanziale(ContoRequestDTO richiestaContoDTO, SqlSession sqlSession, List<String> errori)
			throws ValidazioneException {
		try {
			// oggi il controller chiama questo metodo solo dopo validaConto o
			// validaContoUpdate, che una richiesta nulla l'hanno gia' respinta; il
			// controllo
			// c'e' lo stesso perche' il metodo e' pubblico e non deve dipendere da chi lo
			// chiama
			if (null == richiestaContoDTO) {
				log.debug("[ContoValidation] validaSostanziale - richiesta null: respinta");
				errori.add("Richiesta conto non valorizzata");
			}
			// utente titolare (se l'id manca lo segnala gia' validaConto/validaContoUpdate;
			// qui verifica
			// esistenza e operativita')
			if (null != richiestaContoDTO.getIdUtente()) {
				Utente titolare = new UtenteRepository().findById(sqlSession, richiestaContoDTO.getIdUtente());
				if (UtenteValidation.isDisattivato(titolare)) {
					log.debug("[ContoValidation] validaSostanziale - titolare {} disattivato: respinto",
							richiestaContoDTO.getIdUtente());
					errori.add("utente disattivato con id " + richiestaContoDTO.getIdUtente());
				}

			}
			// carta: opzionale, si verifica solo se valorizzata
			if (null != richiestaContoDTO.getIdCarta()) {
				new CartaRepository().findById(sqlSession, richiestaContoDTO.getIdCarta());
			}
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore tecnico in validaSostanziale");
		}
	}

}
