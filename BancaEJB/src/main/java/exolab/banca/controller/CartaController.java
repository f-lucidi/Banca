package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.CartaConverter;
import exolab.banca.controller.validations.CartaValidation;
import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Carta;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.dto.CartaResponseDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sulle Carte (DTO al confine, conversione qui). TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: riceve la sessione
 * dalla testa (via {@code impostaSessione}) e ci lavora con {@code getSqlSession()},
 * senza gestire la transazione. Carta non ha FK: validazione SOLO strutturale.
 */
@Stateful
public class CartaController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(CartaController.class);

	public List<CartaResponseDTO> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<Carta> listaCarte = new CartaRepository(getSqlSession()).findAll();
			log.debug("trovate {}", listaCarte);
			return CartaConverter.convertiListaInResponse(listaCarte);
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	/**
	 * Lookup per id. Il CartaRepository lancia EntitaNonTrovataException (404) se l'id
	 * non esiste.
	 */
	public CartaResponseDTO findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			Carta cartaTrovata = new CartaRepository(getSqlSession()).findById(id);
			log.debug("trovata {}", cartaTrovata);
			return CartaConverter.convertiCartaInResponse(cartaTrovata);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}

	/**
	 * Inserisce una nuova carta dal DTO. Valida (solo strutturale), converte, delega
	 * l'INSERT (useGeneratedKeys valorizza l'id), poi RICARICA lo stato persistito; il
	 * commit lo fa la testa. Numero carta duplicato -> ViolazioneVincoloException (409).
	 */
	public CartaResponseDTO insert(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo insert, dto={}", richiestaCartaDTO);
		try {
			List<String> erroriValidazione = CartaValidation.validaCarta(richiestaCartaDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			CartaRepository cartaRepository = new CartaRepository(getSqlSession());
			Carta cartaDaInserire = CartaConverter.convertiRichiestaInCarta(richiestaCartaDTO);
			cartaRepository.insert(cartaDaInserire);
			Carta cartaRicaricata = cartaRepository.findById(cartaDaInserire.getId());
			log.debug("inserita {}", cartaRicaricata);
			return CartaConverter.convertiCartaInResponse(cartaRicaricata);
		} finally {
			log.debug("uscita dal metodo insert");
		}
	}

	/**
	 * Aggiorna una carta esistente (id nel DTO). Valida (solo strutturale), verifica
	 * l'esistenza (404 se manca), converte e aggiorna, poi ricarica; il commit lo fa la
	 * testa. Numero carta duplicato -> ViolazioneVincoloException (409).
	 */
	public CartaResponseDTO update(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo update, dto={}", richiestaCartaDTO);
		try {
			List<String> erroriValidazione = CartaValidation.validaCartaUpdate(richiestaCartaDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			CartaRepository cartaRepository = new CartaRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di aggiornare
			cartaRepository.findById(richiestaCartaDTO.getId());
			Carta cartaDaAggiornare = CartaConverter.convertiRichiestaInCarta(richiestaCartaDTO);
			cartaRepository.update(cartaDaAggiornare);
			Carta cartaRicaricata = cartaRepository.findById(richiestaCartaDTO.getId());
			log.debug("aggiornata {}", cartaRicaricata);
			return CartaConverter.convertiCartaInResponse(cartaRicaricata);
		} finally {
			log.debug("uscita dal metodo update");
		}
	}

	/**
	 * Elimina una carta per id. Prima verifica l'esistenza (404 se manca), poi elimina;
	 * il commit lo fa la testa. Carta ancora referenziata (FK da conto) ->
	 * ViolazioneVincoloException (409).
	 */
	public void delete(Integer id) throws BusinessException {
		log.debug("inizio metodo delete, id={}", id);
		try {
			CartaRepository cartaRepository = new CartaRepository(getSqlSession());
			// esistenza: se manca lancia EntitaNonTrovataException prima di toccare il DB
			cartaRepository.findById(id);
			cartaRepository.delete(id);
			log.debug("eliminata carta con id {}", id);
		} finally {
			log.debug("uscita dal metodo delete");
		}
	}
}
