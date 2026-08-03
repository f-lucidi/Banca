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
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Validazione della richiesta di Movimento. Schema di Libreria:
 * <ul>
 *   <li>{@link #validaMovimento} - CREATE: idConto, idTipoTransazione, importo
 *       (positivo);</li>
 *   <li>{@link #validaMovimentoUpdate} - UPDATE: id + causale (in update si cambia
 *       la SOLA causale, gli altri campi sono immutabili);</li>
 *   <li>{@link #validaSostanziale} - esistenza a DB di conto e tipoTransazione, e
 *       causale obbligatoria per il solo PAGAMENTO.</li>
 * </ul>
 * La causale NON si valida in {@link #validaMovimento}: e' obbligatoria solo per il
 * PAGAMENTO (un pagamento dice sempre a chi/perche'), mentre DEPOSITO e PRELIEVO ne
 * fanno a meno. Per saperlo serve la DESCRIZIONE del tipo, che la richiesta porta
 * come solo id: la regola vive quindi in {@link #validaSostanziale}, che il tipo lo
 * rilegge gia' da DB.
 *
 * dataMovimento NON si valida (la mette il server).
 *
 * Tutte RICEVONO dal chiamante la lista degli errori gia' inizializzata e vi
 * ACCUMULANO dentro, come l'intera famiglia delle *Validation. Tutte e tre hanno un
 * solo esito possibile, il 400, quindi in fondo al metodo LANCIANO
 * {@link ValidazioneException} da sole, senza che il controller debba fare nessun
 * {@code isEmpty()}. Il throw sta SEMPRE in fondo, sugli errori completi, mai al
 * primo campo sbagliato.
 */
public class MovimentoValidation {
	private static final Logger log = LogManager.getLogger(MovimentoValidation.class);

	private MovimentoValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: FK obbligatorie e importo positivo (la causale la valuta validaSostanziale). */
	public static void validaMovimento(MovimentoRequestDTO richiestaMovimentoDTO, List<String> errori)
			throws ValidazioneException {
		if (null == richiestaMovimentoDTO) {
			log.debug("[MovimentoValidation] validaMovimento - richiesta null: respinta");
			errori.add("Richiesta movimento non valorizzata");
			throw new ValidazioneException(errori);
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
		if (!errori.isEmpty()) {
			log.debug("[MovimentoValidation] validaMovimento - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/** UPDATE: id obbligatorio + causale (l'unico campo modificabile). */
	public static void validaMovimentoUpdate(MovimentoRequestDTO richiestaMovimentoDTO, List<String> errori)
			throws ValidazioneException {
		if (null == richiestaMovimentoDTO) {
			log.debug("[MovimentoValidation] validaMovimentoUpdate - richiesta null: respinta");
			errori.add("Richiesta movimento non valorizzata");
			throw new ValidazioneException(errori);
		}
		if (null == richiestaMovimentoDTO.getId()) {
			errori.add("movimento: id non valorizzato");
		}
		validaCausale(richiestaMovimentoDTO.getCausale(), errori);
		if (!errori.isEmpty()) {
			log.debug("[MovimentoValidation] validaMovimentoUpdate - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}

	/**
	 * Causale: presente e non vuota (la scrive l'operatore).
	 *
	 * E' l'UNICO helper rimasto in questa classe, e resta staccato perche' ha DUE
	 * chiamanti: validaMovimentoUpdate (dove la causale e' l'unico campo modificabile)
	 * e validaSostanziale (dove diventa obbligatoria se il tipo e' un PAGAMENTO).
	 * Inlinearlo significherebbe scrivere due volte la stessa regola.
	 */
	private static void validaCausale(String causale, List<String> errori) {
		if (null == causale || causale.trim().isEmpty()) {
			errori.add("movimento: causale non valorizzata");
		}
	}

	/**
	 * Validazione sostanziale (DB): esistenza di conto e tipoTransazione, e causale
	 * obbligatoria se il tipo e' un PAGAMENTO (per gli altri tipi e' facoltativa).
	 */
	public static void validaSostanziale(MovimentoRequestDTO richiestaMovimentoDTO, SqlSession sqlSession,
			List<String> errori) throws BusinessException {
		// conto (se l'id manca lo segnala gia' validaMovimento; qui verifica esistenza)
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
				if (TipoTransazioneCostanti.PAGAMENTO.equals(tipoTransazione.getDescrizione())) {
					validaCausale(richiestaMovimentoDTO.getCausale(), errori);
				}
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("tipo transazione inesistente con id " + richiestaMovimentoDTO.getIdTipoTransazione());
			}
		}
		if (!errori.isEmpty()) {
			log.debug("[MovimentoValidation] validaSostanziale - respinta: {}", errori);
			throw new ValidazioneException(errori);
		}
	}
}
