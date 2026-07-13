package exolab.banca.controller.validations;

import java.util.ArrayList;
import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Validazione della richiesta di Movimento. Schema di Libreria:
 * <ul>
 *   <li>{@link #validaMovimento} - CREATE: idConto, idTipoTransazione, importo
 *       (positivo), causale;</li>
 *   <li>{@link #validaMovimentoUpdate} - UPDATE: id + causale (in update si cambia
 *       la SOLA causale, gli altri campi sono immutabili);</li>
 *   <li>{@link #validaSostanziale} - esistenza a DB di conto e tipoTransazione.</li>
 * </ul>
 * dataMovimento NON si valida (la mette il server). Accumulano gli errori e
 * ritornano {@code null} (valido) o la lista.
 */
public class MovimentoValidation {
	private static final Logger log = LogManager.getLogger(MovimentoValidation.class);

	private MovimentoValidation() {
		// utility class: solo metodi statici
	}

	/** CREATE: FK obbligatorie, importo positivo, causale presente. */
	public static List<String> validaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) {
		List<String> errori = new ArrayList<>();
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
		validaImporto(richiestaMovimentoDTO.getImporto(), errori);
		validaCausale(richiestaMovimentoDTO.getCausale(), errori);
		return errori.isEmpty() ? null : errori;
	}

	/** UPDATE: id obbligatorio + causale (l'unico campo modificabile). */
	public static List<String> validaMovimentoUpdate(MovimentoRequestDTO richiestaMovimentoDTO) {
		List<String> errori = new ArrayList<>();
		if (null == richiestaMovimentoDTO) {
			log.debug("[MovimentoValidation] validaMovimentoUpdate - richiesta null: respinta");
			errori.add("Richiesta movimento non valorizzata");
			return errori;
		}
		if (null == richiestaMovimentoDTO.getId()) {
			errori.add("movimento: id non valorizzato");
		}
		validaCausale(richiestaMovimentoDTO.getCausale(), errori);
		return errori.isEmpty() ? null : errori;
	}

	/** Importo: presente e strettamente positivo (il segno lo decide il tipo, non il client). */
	private static void validaImporto(Double importo, List<String> errori) {
		if (null == importo) {
			errori.add("movimento: importo non valorizzato");
		} else if (importo <= 0) {
			errori.add("movimento: importo deve essere positivo");
		}
	}

	/** Causale: presente e non vuota (la scrive l'operatore). */
	private static void validaCausale(String causale, List<String> errori) {
		if (null == causale || causale.trim().isEmpty()) {
			errori.add("movimento: causale non valorizzata");
		}
	}

	/** Validazione sostanziale (DB): esistenza di conto e tipoTransazione. */
	public static List<String> validaSostanziale(MovimentoRequestDTO richiestaMovimentoDTO, SqlSession sqlSession)
			throws BusinessException {
		List<String> errori = new ArrayList<>();
		// conto (se l'id manca lo segnala gia' validaMovimento; qui verifica esistenza)
		if (null != richiestaMovimentoDTO.getIdConto()) {
			try {
				new ContoRepository().findById(sqlSession, richiestaMovimentoDTO.getIdConto());
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("conto inesistente con id " + richiestaMovimentoDTO.getIdConto());
			}
		}
		// tipoTransazione
		if (null != richiestaMovimentoDTO.getIdTipoTransazione()) {
			try {
				new TipoTransazioneRepository().findById(sqlSession, richiestaMovimentoDTO.getIdTipoTransazione());
			} catch (EntitaNonTrovataException eccezione) {
				errori.add("tipo transazione inesistente con id " + richiestaMovimentoDTO.getIdTipoTransazione());
			}
		}
		return errori.isEmpty() ? null : errori;
	}
}
