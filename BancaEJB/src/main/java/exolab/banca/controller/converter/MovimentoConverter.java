package exolab.banca.controller.converter;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.MovimentoRigaResponseDTO;
import exolab.banca.utility.dto.TipoTransazioneResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore {@code DTO <-> entity} per il Movimento. Converter PURO (nessuna SqlSession).
 *
 * In ingresso valorizza le FK come "scheletri" (solo id): conto e tipoTransazione.
 * NON imposta dataMovimento: la decide il server (il controller la mette all'insert),
 * ne' l'importo con segno (in entity l'importo resta positivo, il segno lo applica
 * CalcoloSaldo al saldo).
 *
 * In risposta RIUSA {@link ContoConverter} per il conto annidato (con utente e carta)
 * e annida il tipoTransazione come DTO (id + descrizione), come UtenteConverter annida il ruolo.
 */
public class MovimentoConverter {
	private static final Logger log = LogManager.getLogger(MovimentoConverter.class);

	private MovimentoConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * DTO di richiesta -> entity "scheletro" (conto/tipoTransazione con solo id).
	 *
	 * NON valida la richiesta: la non-nullita' del DTO la garantisce
	 * {@code MovimentoValidation.validaMovimento}, che il controller chiama PRIMA di
	 * arrivare qui.
	 */
	public static Movimento convertiRichiestaInMovimento(MovimentoRequestDTO richiestaMovimentoDTO)
			throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInMovimento, dto={}", richiestaMovimentoDTO);
		Movimento movimentoEntity = new Movimento();
		// id presente solo in update; in create resta null (l'INSERT lo ignora, useGeneratedKeys)
		movimentoEntity.setId(richiestaMovimentoDTO.getId());
		movimentoEntity.setImporto(richiestaMovimentoDTO.getImporto());
		movimentoEntity.setCausale(richiestaMovimentoDTO.getCausale());
		// dataMovimento NON impostata qui: la mette il server all'insert (LocalDateTime.now())

		// conto come scheletro: solo id (obbligatorio)
		Conto contoScheletro = new Conto();
		contoScheletro.setId(richiestaMovimentoDTO.getIdConto());
		movimentoEntity.setConto(contoScheletro);

		// tipoTransazione come scheletro: solo id (obbligatorio)
		TipoTransazione tipoScheletro = new TipoTransazione();
		tipoScheletro.setId(richiestaMovimentoDTO.getIdTipoTransazione());
		movimentoEntity.setTipoTransazione(tipoScheletro);

		log.debug("entity convertita: {}", movimentoEntity);
		return movimentoEntity;
	}

	/**
	 * Entity -> DTO di risposta: scalari + conto e tipoTransazione annidati. Il conto
	 * riusa ContoConverter (utente con ruolo, carta); il tipoTransazione si annida qui
	 * (lookup semplice), come UtenteConverter fa con il ruolo.
	 */
	public static MovimentoResponseDTO convertiMovimentoInResponse(Movimento movimentoEntity) throws BusinessException {
		log.debug("inizio metodo convertiMovimentoInResponse, entity={}", movimentoEntity);
		if (null == movimentoEntity) {
			throw new BusinessException("Movimento da convertire non valorizzato");
		}
		MovimentoResponseDTO movimentoResponseDTO = new MovimentoResponseDTO();
		movimentoResponseDTO.setId(movimentoEntity.getId());
		movimentoResponseDTO.setImporto(movimentoEntity.getImporto());
		movimentoResponseDTO.setCausale(movimentoEntity.getCausale());
		movimentoResponseDTO.setDataMovimento(movimentoEntity.getDataMovimento());

		// conto annidato (sempre presente): riuso ContoConverter (utente con ruolo + carta)
		if (null != movimentoEntity.getConto()) {
			movimentoResponseDTO.setConto(ContoConverter.convertiContoInResponse(movimentoEntity.getConto()));
		}
		// tipoTransazione annidato (sempre presente): lookup semplice, converto qui
		if (null != movimentoEntity.getTipoTransazione()) {
			TipoTransazioneResponseDTO tipoResponseDTO = new TipoTransazioneResponseDTO();
			tipoResponseDTO.setId(movimentoEntity.getTipoTransazione().getId());
			tipoResponseDTO.setDescrizione(movimentoEntity.getTipoTransazione().getDescrizione());
			movimentoResponseDTO.setTipoTransazione(tipoResponseDTO);
		}

		log.debug("response convertita: {}", movimentoResponseDTO);
		return movimentoResponseDTO;
	}

	/** Converte una lista di entity Movimento in lista di MovimentoResponseDTO (ricca). */
	public static List<MovimentoResponseDTO> convertiListaInResponse(List<Movimento> movimentiEntity)
			throws BusinessException {
		log.debug("inizio metodo convertiListaInResponse");
		List<MovimentoResponseDTO> movimentiResponseDTO = new ArrayList<>();
		if (null != movimentiEntity) {
			for (Movimento movimentoEntity : movimentiEntity) {
				movimentiResponseDTO.add(convertiMovimentoInResponse(movimentoEntity));
			}
		}
		log.debug("convertiti {} movimenti in response", movimentiResponseDTO.size());
		return movimentiResponseDTO;
	}

	/**
	 * RIDUCE il DTO ricco alla RIGA magra dell'estratto conto: tiene scalari e
	 * tipoTransazione, lascia cadere il conto (utente/carta). Non riparte dall'entity
	 * apposta: cosi' la scrematura per ruolo resta sui DTO ricchi con l'UNICO predicato
	 * {@code ContoValidation.isVisibileAlCliente(ContoResponseDTO, ...)}, e qui si toglie
	 * solo cio' che non deve viaggiare.
	 */
	public static MovimentoRigaResponseDTO convertiResponseInRiga(MovimentoResponseDTO movimentoResponseDTO)
			throws BusinessException {
		log.debug("inizio metodo convertiResponseInRiga, dto={}", movimentoResponseDTO);
		if (null == movimentoResponseDTO) {
			throw new BusinessException("Movimento da convertire non valorizzato");
		}
		MovimentoRigaResponseDTO movimentoRigaDTO = new MovimentoRigaResponseDTO();
		movimentoRigaDTO.setId(movimentoResponseDTO.getId());
		movimentoRigaDTO.setImporto(movimentoResponseDTO.getImporto());
		movimentoRigaDTO.setCausale(movimentoResponseDTO.getCausale());
		movimentoRigaDTO.setDataMovimento(movimentoResponseDTO.getDataMovimento());
		// il tipoTransazione e' gia' un DTO: lo si riusa cosi' com'e'
		movimentoRigaDTO.setTipoTransazione(movimentoResponseDTO.getTipoTransazione());
		log.debug("riga convertita: {}", movimentoRigaDTO);
		return movimentoRigaDTO;
	}

	/** Riduce una lista di MovimentoResponseDTO ricchi a lista MAGRA di MovimentoRigaResponseDTO. */
	public static List<MovimentoRigaResponseDTO> convertiListaInRighe(List<MovimentoResponseDTO> movimentiResponseDTO)
			throws BusinessException {
		log.debug("inizio metodo convertiListaInRighe");
		List<MovimentoRigaResponseDTO> movimentiRigaDTO = new ArrayList<>();
		if (null != movimentiResponseDTO) {
			for (MovimentoResponseDTO movimentoResponseDTO : movimentiResponseDTO) {
				movimentiRigaDTO.add(convertiResponseInRiga(movimentoResponseDTO));
			}
		}
		log.debug("convertiti {} movimenti in righe", movimentiRigaDTO.size());
		return movimentiRigaDTO;
	}
}
