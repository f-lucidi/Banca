package exolab.banca.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.CartaConverter;
import exolab.banca.controller.interfaces.ICartaController;
import exolab.banca.controller.policy.AutorizzazioneValidator;
import exolab.banca.controller.validations.CartaValidation;
import exolab.banca.controller.validations.UtenteValidation;
import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Carta;
import exolab.banca.model.Conto;
import exolab.banca.model.Chiamante;
import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sulle Carte (DTO al confine, conversione qui). TENTACOLO
 * AUTONOMO: creaCarta parte e finisce qui, quindi la sessione la gestisce lui
 * (begin/commit) e CartaApiImpl si inietta questo controller.
 *
 * creaCarta e' CROSS-ENTITA' ma in UNA sola transazione: inserisce la carta e
 * poi ne scrive l'id su CONTO.ID_CARTA (la carta e il conto vivono nella stessa
 * sessione, un solo commit). L'intestatario della carta (colonna NOT NULL) e'
 * il TITOLARE del conto, riletto da DB: il form non lo chiede.
 */
@Stateful
public class CartaController extends SqlSessionHandler implements ICartaController {
	private static final Logger log = LogManager.getLogger(CartaController.class);

	/**
	 * AUTONOMO: creazione carta + associazione al conto, riservata all'operatore.
	 * Scrittura: commit qui.
	 */
	@Override
	public void creaCarta(CartaRequestDTO richiestaCartaDTO) throws BusinessException {
		log.debug("inizio metodo creaCarta");
		try {
			// creazione carta riservata all'operatore: autenticazione + ADMIN, PRIMA di
			// begin()
			List<String> errori = new ArrayList<>();
			// identita' del chiamante (400) col validatore UNICO condiviso, PRIMA di risolverla
			if (UtenteValidation.validaSintatticaIdentitaChiamante(richiestaCartaDTO.getCodiceAccount(),
					richiestaCartaDTO.getEmailChiamante(), errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			}
			Chiamante utenteDaVerificare = new UtenteController().identificaChiamante(getSqlSession(),
					richiestaCartaDTO.getCodiceAccount().trim(), richiestaCartaDTO.getEmailChiamante().trim());
			if (AutorizzazioneValidator.verificaOperatore(utenteDaVerificare, errori).size() > 0) {
				throw new BusinessException(TipoErrore.ACCESSO_NEGATO, String.join("; ", errori));
			}
			// numero carta normalizzato a sole cifre PRIMA di validare: il form lo manda
			// formattato (es. "4242 4242 4242 4242"), la regex NUMERO_CARTA vuole solo
			// cifre
			else if (null != richiestaCartaDTO.getNumeroCarta()) {
				richiestaCartaDTO.setNumeroCarta(richiestaCartaDTO.getNumeroCarta().replaceAll("[\\s-]", ""));
			}
			// validazione STRUTTURALE (formato numero/cvv/scadenza + conto valorizzato):
			// accumula la lista, decide qui con size() -> 400
			CartaValidation.validaSintatticaCreazione(richiestaCartaDTO, errori);
			if (errori.size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// il conto deve esistere: 404 se manca. L'intestatario della carta = titolare
				// del conto.
				Conto conto = new ContoRepository().findById(getSqlSession(), richiestaCartaDTO.getIdContoCorrente());
				controllaPreesistenzaCarta(conto);
				begin();
				// inserisco la carta (intestatario = titolare del conto). numero duplicato ->
				// 409
				Carta cartaDaInserire = CartaConverter.convertiRichiestaInCarta(richiestaCartaDTO,
						conto.getUtente().getId());
				new CartaRepository().insert(getSqlSession(), cartaDaInserire);
				// associo la carta appena creata al conto (scrivo CONTO.ID_CARTA); l'update
				// riscrive iban/utente dal conto gia' riletto, quindi restano invariati
				conto.setCarta(cartaDaInserire);
				conto.setDataUltimoAggiornamento(LocalDateTime.now());
				new ContoRepository().update(getSqlSession(), conto);
				// il frontend usa solo success/message: niente reload della carta ne' DTO di
				// risposta
				commit();
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore di validazione in creaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("creaCarta");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("creaCarta");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaCarta, eseguo rollback", eccezione);
			rollbackSeAttiva("creaCarta");
			throw new BusinessException("Errore durante l'operazione creaCarta", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaCarta");
		}
	}

	private void controllaPreesistenzaCarta(Conto conto) throws BusinessException {
		// un conto ha AL MASSIMO una carta (CONTO.ID_CARTA UNIQUE, 1-a-1): se ne ha
		// gia'
		// una, 409 - non la sovrascrivo orfanando la vecchia
		if (null != conto.getCarta() && null != conto.getCarta().getId()) {
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO, "Il conto ha gia' una carta associata");
		}
	}
}
