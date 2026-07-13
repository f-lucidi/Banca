package exolab.banca.controller;

import java.time.LocalDateTime;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.ContoConverter;
import exolab.banca.controller.validations.ContoValidation;
import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.utility.calcolo.CalcoloSaldo;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sui Conti (DTO al confine, conversione qui). TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: riceve la sessione
 * dalla testa (via {@code impostaSessione}) e ci lavora con {@code getSqlSession()},
 * senza gestire la transazione. Ospita la logica del SALDO: nelle operazioni sui
 * Movimenti la testa registra il movimento e poi chiede a questo tentacolo di
 * applicare/stornare l'effetto sul saldo ({@link #applicaMovimentoAlSaldo} /
 * {@link #stornaMovimentoDalSaldo}), tutto sulla stessa sessione -> atomico, un solo commit.
 */
@Stateful
public class ContoController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(ContoController.class);

	// helper di calcolo del saldo: applica/storna il delta con la guardia sui fondi
	private final CalcoloSaldo calcoloSaldo = new CalcoloSaldo();

	public List<ContoResponseDTO> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Conto> listaConti = new ContoRepository(getSqlSession()).findAll();
			log.debug("trovati {}", listaConti);
			return ContoConverter.convertiListaInResponse(listaConti);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Lookup per id. Il ContoRepository lancia EntitaNonTrovataException (404) se l'id
	 * non esiste.
	 */
	public ContoResponseDTO findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Conto contoTrovato = new ContoRepository(getSqlSession()).findById(id);
			log.debug("trovato {}", contoTrovato);
			return ContoConverter.convertiContoInResponse(contoTrovato);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}

	/**
	 * Inserisce un nuovo conto dal DTO. Valida (strutturale + sostanziale utente/carta),
	 * converte, valorizza la dataUltimoAggiornamento (server) e delega l'INSERT (saldo a
	 * 0 dal DB), poi RICARICA con utente/carta annidati; il commit lo fa la testa. FK
	 * inesistente o carta gia' associata -> ViolazioneVincoloException (409).
	 */
	public ContoResponseDTO insert(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo insert, dto={}", richiestaContoDTO);
		try {
			// 1) validazione strutturale (iban/intestatario/idUtente)
			List<String> erroriValidazione = ContoValidation.validaConto(richiestaContoDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB di utente (e carta se valorizzata)
			erroriValidazione = ContoValidation.validaSostanziale(richiestaContoDTO, getSqlSession());
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			ContoRepository contoRepository = new ContoRepository(getSqlSession());
			Conto contoDaInserire = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
			// timestamp dell'attivita' deciso dal SERVER: create = prima attivita'
			contoDaInserire.setDataUltimoAggiornamento(LocalDateTime.now());
			contoRepository.insert(contoDaInserire);
			Conto contoRicaricato = contoRepository.findById(contoDaInserire.getId());
			log.debug("inserito {}", contoRicaricato);
			return ContoConverter.convertiContoInResponse(contoRicaricato);
		} finally {
			log.debug("uscita dal metodo insert");
		}
	}

	/**
	 * Aggiorna un conto esistente (id nel DTO). Valida (strutturale con id + sostanziale),
	 * verifica l'esistenza (404 se manca), converte, aggiorna il timestamp e aggiorna; il
	 * SALDO non viene toccato e il commit lo fa la testa. Poi ricarica. Vincoli (iban
	 * duplicato, carta gia' associata) -> ViolazioneVincoloException (409).
	 */
	public ContoResponseDTO update(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo update, dto={}", richiestaContoDTO);
		try {
			List<String> erroriValidazione = ContoValidation.validaContoUpdate(richiestaContoDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			erroriValidazione = ContoValidation.validaSostanziale(richiestaContoDTO, getSqlSession());
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			ContoRepository contoRepository = new ContoRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			contoRepository.findById(richiestaContoDTO.getId());
			Conto contoDaAggiornare = ContoConverter.convertiRichiestaInConto(richiestaContoDTO);
			// ogni update e' un'attivita' sul conto: aggiorno il timestamp lato server
			contoDaAggiornare.setDataUltimoAggiornamento(LocalDateTime.now());
			contoRepository.update(contoDaAggiornare);
			Conto contoRicaricato = contoRepository.findById(richiestaContoDTO.getId());
			log.debug("aggiornato {}", contoRicaricato);
			return ContoConverter.convertiContoInResponse(contoRicaricato);
		} finally {
			log.debug("uscita dal metodo update");
		}
	}

	/**
	 * Elimina un conto per id. Prima verifica l'esistenza (404 se manca), poi elimina; il
	 * commit lo fa la testa. Conto ancora referenziato (FK da movimento) ->
	 * ViolazioneVincoloException (409).
	 */
	public void delete(Integer id) throws BusinessException {
		log.debug("inizio metodo delete, id={}", id);
		try {
			ContoRepository contoRepository = new ContoRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB
			contoRepository.findById(id);
			contoRepository.delete(id);
			log.debug("eliminato conto con id {}", id);
		} finally {
			log.debug("uscita dal metodo delete");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): APPLICA
	 * l'effetto del movimento sul saldo del suo conto. Calcola il nuovo saldo (fondi
	 * insufficienti -> 409), lo scrive nell'aggregato in memoria (cosi' la response mostra
	 * il saldo nuovo) e aggiorna saldo+timestamp del conto. NIENTE commit: lo fa la testa.
	 */
	public void applicaMovimentoAlSaldo(Movimento movimento) throws BusinessException {
		log.debug("inizio metodo applicaMovimentoAlSaldo, idMovimento={}", movimento.getId());
		try {
			Conto conto = movimento.getConto();
			Double nuovoSaldo = calcoloSaldo.saldoDopoApplicazione(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			conto.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository(getSqlSession()).aggiornaSaldo(conto);
			log.debug("saldo applicato, nuovoSaldo={}", nuovoSaldo);
		} finally {
			log.debug("uscita dal metodo applicaMovimentoAlSaldo");
		}
	}

	/**
	 * CROSS-ENTITA' (usato dall'orchestrazione dei Movimenti nella testa): STORNA
	 * l'effetto del movimento sul saldo (rimette il delta) prima di eliminarlo. Calcola il
	 * saldo post-storno (sotto zero -> 409, niente eliminazione) e aggiorna saldo+timestamp
	 * del conto. NIENTE commit: lo fa la testa.
	 */
	public void stornaMovimentoDalSaldo(Movimento movimento) throws BusinessException {
		log.debug("inizio metodo stornaMovimentoDalSaldo, idMovimento={}", movimento.getId());
		try {
			Conto conto = movimento.getConto();
			Double nuovoSaldo = calcoloSaldo.saldoDopoStorno(conto.getSaldo(), movimento.getImporto(),
					movimento.getTipoTransazione().getDescrizione());
			conto.setSaldo(nuovoSaldo);
			conto.setDataUltimoAggiornamento(LocalDateTime.now());
			new ContoRepository(getSqlSession()).aggiornaSaldo(conto);
			log.debug("saldo stornato, nuovoSaldo={}", nuovoSaldo);
		} finally {
			log.debug("uscita dal metodo stornaMovimentoDalSaldo");
		}
	}
}
