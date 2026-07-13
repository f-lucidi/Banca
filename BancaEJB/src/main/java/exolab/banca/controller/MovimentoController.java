package exolab.banca.controller;

import java.time.LocalDateTime;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.controller.validations.MovimentoValidation;
import exolab.banca.crud.MovimentoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sui Movimenti. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: riceve la sessione
 * dalla testa (via {@code impostaSessione}) e ci lavora con {@code getSqlSession()},
 * senza gestire la transazione. Qui vivono le operazioni PROPRIE del movimento; l'effetto
 * sul saldo del conto lo applica il {@link ContoController} (altro tentacolo), coordinato
 * dalla testa. Per abilitare l'orchestrazione, la create e' spezzata in {@link #registra}
 * (inserisce e rilegge l'aggregato) e la delete in {@link #caricaPerStorno} + {@link #rimuovi}.
 */
@Stateful
public class MovimentoController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(MovimentoController.class);

	public List<MovimentoResponseDTO> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Movimento> listaMovimenti = new MovimentoRepository(getSqlSession()).findAll();
			log.debug("trovati {}", listaMovimenti);
			return MovimentoConverter.convertiListaInResponse(listaMovimenti);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Lookup per id. Il MovimentoRepository lancia EntitaNonTrovataException (404) se
	 * l'id non esiste.
	 */
	public MovimentoResponseDTO findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Movimento movimentoTrovato = new MovimentoRepository(getSqlSession()).findById(id);
			log.debug("trovato {}", movimentoTrovato);
			return MovimentoConverter.convertiMovimentoInResponse(movimentoTrovato);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}

	/**
	 * REGISTRA il movimento (senza toccare il saldo): valida (strutturale + esistenza
	 * conto/tipo), converte, valorizza la dataMovimento (now(), decisa dal server),
	 * inserisce e RILEGGE l'aggregato. Ritorna l'entity Movimento con dentro conto (saldo
	 * attuale) e tipoTransazione (descrizione), cosi' la testa puo' far applicare il saldo
	 * al {@link ContoController}. NIENTE commit.
	 */
	public Movimento registra(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo registra, dto={}", richiestaMovimentoDTO);
		try {
			// 1) validazione strutturale (idConto, idTipoTransazione, importo>0, causale)
			List<String> erroriValidazione = MovimentoValidation.validaMovimento(richiestaMovimentoDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB di conto e tipoTransazione
			erroriValidazione = MovimentoValidation.validaSostanziale(richiestaMovimentoDTO, getSqlSession());
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 3) inserisco il movimento (scheletri conto/tipo con solo id); la data la decide il SERVER
			MovimentoRepository movimentoRepository = new MovimentoRepository(getSqlSession());
			Movimento movimentoDaInserire = MovimentoConverter.convertiRichiestaInMovimento(richiestaMovimentoDTO);
			movimentoDaInserire.setDataMovimento(LocalDateTime.now());
			movimentoRepository.insert(movimentoDaInserire);
			// 4) rileggo l'aggregato: porta dentro conto (con saldo) e tipoTransazione (con descrizione)
			Movimento movimentoInserito = movimentoRepository.findById(movimentoDaInserire.getId());
			log.debug("registrato {}", movimentoInserito);
			return movimentoInserito;
		} finally {
			log.debug("uscita dal metodo registra");
		}
	}

	/**
	 * Aggiorna la SOLA causale di un movimento esistente (id + causale nel DTO). Un
	 * movimento e' una scrittura di libro mastro: importo/conto/tipo/data sono immutabili
	 * (cambiarli falserebbe il saldo), quindi qui NON si tocca il saldo. Valida, verifica
	 * l'esistenza (404 se manca), aggiorna, ricarica; il commit lo fa la testa.
	 */
	public MovimentoResponseDTO aggiornaCausale(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaCausale, dto={}", richiestaMovimentoDTO);
		try {
			List<String> erroriValidazione = MovimentoValidation.validaMovimentoUpdate(richiestaMovimentoDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			MovimentoRepository movimentoRepository = new MovimentoRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			movimentoRepository.findById(richiestaMovimentoDTO.getId());
			// entity minimale: solo id + causale (l'update SQL tocca la sola CAUSALE)
			Movimento movimentoDaAggiornare = new Movimento();
			movimentoDaAggiornare.setId(richiestaMovimentoDTO.getId());
			movimentoDaAggiornare.setCausale(richiestaMovimentoDTO.getCausale());
			movimentoRepository.update(movimentoDaAggiornare);
			Movimento movimentoRicaricato = movimentoRepository.findById(richiestaMovimentoDTO.getId());
			log.debug("aggiornato {}", movimentoRicaricato);
			return MovimentoConverter.convertiMovimentoInResponse(movimentoRicaricato);
		} finally {
			log.debug("uscita dal metodo aggiornaCausale");
		}
	}

	/**
	 * Carica l'aggregato Movimento per lo STORNO (delete): rilegge il movimento (404 se
	 * manca) con dentro conto (saldo) e tipoTransazione (descrizione), cosi' la testa puo'
	 * far calcolare al {@link ContoController} il saldo post-storno prima di eliminare.
	 */
	public Movimento caricaPerStorno(Integer id) throws BusinessException {
		log.debug("inizio metodo caricaPerStorno, id={}", id);
		try {
			Movimento movimento = new MovimentoRepository(getSqlSession()).findById(id);
			log.debug("caricato per storno {}", movimento);
			return movimento;
		} finally {
			log.debug("uscita dal metodo caricaPerStorno");
		}
	}

	/**
	 * Elimina la riga del movimento (senza toccare il saldo): lo storno del saldo lo
	 * applica prima la testa (via {@link ContoController}), nella stessa transazione.
	 * NIENTE commit.
	 */
	public void rimuovi(Integer id) throws BusinessException {
		log.debug("inizio metodo rimuovi, id={}", id);
		try {
			new MovimentoRepository(getSqlSession()).delete(id);
			log.debug("rimosso movimento con id {}", id);
		} finally {
			log.debug("uscita dal metodo rimuovi");
		}
	}
}
