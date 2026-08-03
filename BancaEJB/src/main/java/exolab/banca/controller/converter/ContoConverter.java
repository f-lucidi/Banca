package exolab.banca.controller.converter;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.model.Carta;
import exolab.banca.model.Conto;
import exolab.banca.model.Utente;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.StatoResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Convertitore {@code DTO <-> entity} per il Conto. Converter PURO (nessuna SqlSession).
 *
 * In ingresso valorizza le FK come "scheletri" (solo id): utente (obbligatorio) e
 * carta (opzionale, id null se assente). Il SALDO non viene toccato: alla create
 * lo mette il DB (DEFAULT 0), in update non si aggiorna.
 *
 * In risposta RIUSA {@link UtenteConverter} e {@link CartaConverter} per costruire
 * i DTO annidati (utente con ruolo, carta senza pin/cvv).
 */
public class ContoConverter {
	private static final Logger log = LogManager.getLogger(ContoConverter.class);

	private ContoConverter() {
		// utility class: solo metodi statici
	}

	/**
	 * DTO di richiesta -> entity "scheletro" (utente/carta con solo id).
	 *
	 * NON valida la richiesta: la non-nullita' del DTO la garantisce
	 * {@code ContoValidation.validaConto} (o validaContoUpdate), che il controller
	 * chiama PRIMA di arrivare qui. Un converter converte; giudicare l'input e' delle
	 * *Validation, e duplicare qui il controllo significava tenere la stessa regola
	 * in due posti.
	 */
	public static Conto convertiRichiestaInConto(ContoRequestDTO richiestaContoDTO) throws BusinessException {
		log.debug("inizio metodo convertiRichiestaInConto, dto={}", richiestaContoDTO);
		Conto contoEntity = new Conto();
		// id presente solo in update; in create resta null (l'INSERT lo ignora, useGeneratedKeys)
		contoEntity.setId(richiestaContoDTO.getId());
		contoEntity.setIban(richiestaContoDTO.getIban());
		contoEntity.setIntestatario(richiestaContoDTO.getIntestatario());
		// SALDO non impostato: lo gestisce il server (DB DEFAULT 0 / non modificabile in update)

		// utente (titolare) come scheletro: solo id (obbligatorio)
		Utente utenteScheletro = new Utente();
		utenteScheletro.setId(richiestaContoDTO.getIdUtente());
		contoEntity.setUtente(utenteScheletro);

		// carta come scheletro: solo id (null se nessuna carta -> ID_CARTA null, niente NPE su #{carta.id})
		Carta cartaScheletro = new Carta();
		cartaScheletro.setId(richiestaContoDTO.getIdCarta());
		contoEntity.setCarta(cartaScheletro);

		log.debug("entity convertita: {}", contoEntity);
		return contoEntity;
	}

	/**
	 * Entity -> DTO di risposta: scalari + utente e carta annidati, riusando i
	 * converter dedicati. utente e' sempre presente; carta e' opzionale (puo' essere null).
	 */
	public static ContoResponseDTO convertiContoInResponse(Conto contoEntity) throws BusinessException {
		log.debug("inizio metodo convertiContoInResponse, entity={}", contoEntity);
		if (null == contoEntity) {
			throw new BusinessException("Conto da convertire non valorizzato");
		}
		ContoResponseDTO contoResponseDTO = new ContoResponseDTO();
		contoResponseDTO.setId(contoEntity.getId());
		contoResponseDTO.setIban(contoEntity.getIban());
		contoResponseDTO.setIntestatario(contoEntity.getIntestatario());
		contoResponseDTO.setSaldo(contoEntity.getSaldo());
		contoResponseDTO.setDataUltimoAggiornamento(contoEntity.getDataUltimoAggiornamento());

		// utente annidato (sempre presente): riuso UtenteConverter (che annida il ruolo)
		if (null != contoEntity.getUtente()) {
			contoResponseDTO.setUtente(UtenteConverter.convertiUtenteInResponse(contoEntity.getUtente()));
		}
		// carta annidata (opzionale): riuso CartaConverter (che esclude pin/cvv)
		if (null != contoEntity.getCarta()) {
			contoResponseDTO.setCarta(CartaConverter.convertiCartaInResponse(contoEntity.getCarta()));
		}
		// stato annidato: e' il dato su cui il frontend distingue il conto disattivato,
		// che solo l'operatore vede (al cliente i disattivati non arrivano proprio)
		if (null != contoEntity.getStato()) {
			StatoResponseDTO statoResponseDTO = new StatoResponseDTO();
			statoResponseDTO.setId(contoEntity.getStato().getId());
			statoResponseDTO.setDescrizioneStato(contoEntity.getStato().getDescrizioneStato());
			contoResponseDTO.setStato(statoResponseDTO);
		} else {
			log.debug("stato nullo, response senza stato");
		}

		log.debug("response convertita: {}", contoResponseDTO);
		return contoResponseDTO;
	}

	/** Converte una lista di entity Conto in lista di ContoResponseDTO. */
	public static List<ContoResponseDTO> convertiListaInResponse(List<Conto> contiEntity) throws BusinessException {
		log.debug("inizio metodo convertiListaInResponse");
		List<ContoResponseDTO> contiResponseDTO = new ArrayList<>();
		if (null != contiEntity) {
			for (Conto contoEntity : contiEntity) {
				contiResponseDTO.add(convertiContoInResponse(contoEntity));
			}
		}
		log.debug("convertiti {} conti in response", contiResponseDTO.size());
		return contiResponseDTO;
	}
}
