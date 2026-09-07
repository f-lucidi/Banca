package exolab.banca.controller.validations;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.constants.TipoTransazioneCostanti;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione della richiesta di Movimento. Schema di Libreria:
 * <ul>
 *   <li>{@link #validaMovimento} - CREATE: idConto, idTipoTransazione, importo
 *       (positivo);</li>
 *   <li>{@link #validaSostanziale} - esistenza a DB di conto e tipoTransazione, e
 *       causale obbligatoria per il solo PAGAMENTO.</li>
 * </ul>
 * L'identita' del chiamante (codice + email) NON si valida qui: e' centralizzata in
 * {@code UtenteValidation.validaSintatticaIdentitaChiamante}, condivisa da letture,
 * pagamenti e CRUD.
 * La causale NON si valida in {@link #validaMovimento}: e' obbligatoria solo per il
 * PAGAMENTO (un pagamento dice sempre a chi/perche'), mentre DEPOSITO e PRELIEVO ne
 * fanno a meno. Per saperlo serve la DESCRIZIONE del tipo, che la richiesta porta
 * come solo id: la regola vive quindi in {@link #validaSostanziale}, che il tipo lo
 * rilegge gia' da DB.
 *
 * dataMovimento NON si valida (la mette il server).
 *
 * Tutte RICEVONO dal chiamante la lista degli errori gia' inizializzata, vi
 * ACCUMULANO dentro e la RITORNANO, come l'intera famiglia delle *Validation: e' il
 * controller a fare {@code size()}/{@code isEmpty()} e a decidere il 400. Il corpo e'
 * avvolto in un unico {@code try/catch(Exception) -> ValidazioneException} per il solo
 * errore TECNICO; le respinte NON lanciano, accumulano sugli errori completi (mai al
 * primo campo sbagliato).
 */
public class MovimentoValidation {
	private static final Logger log = LogManager.getLogger(MovimentoValidation.class);

	private MovimentoValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: FK obbligatorie e importo positivo (la causale la valuta validaSostanziale). */
	public static List<String> validaMovimento(MovimentoRequestDTO richiestaMovimentoDTO, List<String> errori)
			throws ValidazioneException {
		try {
			log.debug("[MovimentoValidation] validaMovimento - START");
			// richiesta null: si ferma qui - leggere i getter darebbe NPE. Accumula e RITORNA
			// (non lancia): decide il controller col size().
			if (null == richiestaMovimentoDTO) {
				log.debug("[MovimentoValidation] validaMovimento - richiesta null: respinta");
				errori.add("Richiesta movimento non valorizzata");
				return errori;
			}
			if (null == richiestaMovimentoDTO.getIdConto()) {
				errori.add("movimento: idConto non valorizzato");
			}
			if (null == richiestaMovimentoDTO.getIdTipoTransazione()) {
				errori.add("movimento: idTipoTransazione non valorizzato");
			}
			// importo: presente e strettamente positivo (il segno lo decide il tipo, non il client)
			Double importo = richiestaMovimentoDTO.getImporto();
			if (null == importo) {
				errori.add("movimento: importo non valorizzato");
			} else if (importo <= 0) {
				errori.add("movimento: importo deve essere positivo");
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaMovimento");
		}
	}

	/**
	 * Validazione sostanziale (DB): esistenza di conto e tipoTransazione, e causale
	 * obbligatoria se il tipo e' un PAGAMENTO (per gli altri tipi e' facoltativa).
	 */
	public static List<String> validaSostanziale(MovimentoRequestDTO richiestaMovimentoDTO, SqlSession sqlSession,
			List<String> errori) throws ValidazioneException {
		try {
			log.debug("[MovimentoValidation] validaSostanziale - START");
			// conto (se l'id manca lo segnala gia' validaMovimento; qui verifica esistenza).
			// EntitaNonTrovataException tradotta in errore ACCUMULATO: un id sbagliato nel
			// CORPO e' un 400, non un 404. Il catch unico esterno resta per il solo tecnico.
			if (null != richiestaMovimentoDTO.getIdConto()) {
				try {
					new ContoRepository().findById(sqlSession, richiestaMovimentoDTO.getIdConto());
				} catch (EntitaNonTrovataException eccezione) {
					errori.add("conto inesistente con id " + richiestaMovimentoDTO.getIdConto());
				}
			}
			// tipoTransazione: se esiste, la sua descrizione dice anche se serve la causale
			if (null != richiestaMovimentoDTO.getIdTipoTransazione()) {
				try {
					TipoTransazione tipoTransazione = new TipoTransazioneRepository().findById(sqlSession,
							richiestaMovimentoDTO.getIdTipoTransazione());
					// causale obbligatoria SOLO per il PAGAMENTO (presente e non vuota): un
					// pagamento dice sempre a chi/perche'; DEPOSITO/PRELIEVO ne fanno a meno
					if (TipoTransazioneCostanti.PAGAMENTO.equals(tipoTransazione.getDescrizione())) {
						String causale = richiestaMovimentoDTO.getCausale();
						if (null == causale || causale.trim().isEmpty()) {
							errori.add("movimento: causale non valorizzata");
						}
					}
				} catch (EntitaNonTrovataException eccezione) {
					errori.add("tipo transazione inesistente con id " + richiestaMovimentoDTO.getIdTipoTransazione());
				}
			}
			return errori;
		} catch (Exception eccezione) {
			throw new ValidazioneException("errore inatteso in validaSostanziale");
		}
	}
}
