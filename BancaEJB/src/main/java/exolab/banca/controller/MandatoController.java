package exolab.banca.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MandatoConverter;
import exolab.banca.controller.interfaces.IMandatoController;
import exolab.banca.controller.validations.CartaValidation;
import exolab.banca.controller.validations.MandatoValidation;
import exolab.banca.crud.CartaRepository;
import exolab.banca.crud.ContoRepository;
import exolab.banca.crud.MandatoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.model.Carta;
import exolab.banca.model.Mandato;
import exolab.banca.utility.constants.RegexCostanti;
import exolab.banca.utility.constants.StatoMandatoCostanti;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sui Mandati (DTO al confine, conversione qui). TENTACOLO
 * AUTONOMO come CartaController: creaMandato parte e finisce qui, quindi
 * possiede la sessione (begin/commit) ed e' MandatoApiImpl a iniettarlo.
 *
 * Endpoint ESTERNO server-to-server: l'autenticazione e' per CARTA (le
 * credenziali nel payload), NON per emailChiamante - come iniziaPagamentoCarta,
 * e a differenza di creaCarta che invece e' azione riservata all'operatore.
 */
@Stateful
public class MandatoController extends SqlSessionHandler implements IMandatoController {
	private static final Logger log = LogManager.getLogger(MandatoController.class);

	/** Esito OPACO della verifica carta, identico al pagamento con carta. */
	private static final String CARTA_NON_VALIDA = "dati carta non validi";

	@Override
	public MandatoResponseDTO creaMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException {
		log.debug("inizio metodo creaMandato");
		try {
			List<String> errori = new ArrayList<>();
			// 1) SINTATTICA (400): forma dei campi carta + importo mensile. Accumula la
			// lista, decide qui il controller con size().
			if (MandatoValidation.validaSintatticaSottoscrizione(richiestaDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// 2) VERIFICA CARTA - esito OPACO: carta inesistente e credenziali errate danno
				// lo STESSO messaggio (non fare da oracolo). L'endpoint unico /createPagamento
				// e'
				// TRASPARENTE (rimanda status e messaggio veri), quindi l'opacita' la impongo
				// QUI:
				// catturo l'EntitaNonTrovataException del repository e la ri-mappo sull'opaco,
				// identico al mismatch di credenziali qui sotto.
				Carta cartaValidata = new CartaRepository().findByNumeroCarta(getSqlSession(),
						richiestaDTO.getCarta().getNumeroCarta().trim());
				if (!CartaValidation.controlloCredenzialiValide(richiestaDTO.getCarta(), cartaValidata)) {
					throw new BusinessException(TipoErrore.VALIDAZIONE, CARTA_NON_VALIDA);
				} else {
					// 3) FAIL-FAST: la carta deve avere un conto associato, altrimenti ogni
					// addebito
					// mensile fallirebbe. findByIdCarta lancia EntitaNonTrovataException (404) se
					// il
					// conto non c'e' - il chiamante ha gia' provato di possedere la carta (punto
					// 2),
					// quindi non fa da oracolo. Non addebito nulla qui, verifico solo l'esistenza.
					new ContoRepository().findByIdCarta(getSqlSession(), cartaValidata.getId());
					// 4) RUM univoco generato dal backend
					String rum = generaRum();
					// 5) TRANSAZIONE
					begin();
					Mandato mandatoDaInserire = MandatoConverter.convertiRichiestaInMandato(richiestaDTO,
							cartaValidata.getId(), rum);
					new MandatoRepository().insert(getSqlSession(), mandatoDaInserire);
					commit();
					// il RUM torna al client dentro il response DTO (id/data valorizzati
					// dall'insert)
					return MandatoConverter.convertiMandatoInResponse(mandatoDaInserire);
				}
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore di validazione in creaMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMandato");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in creaMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMandato");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in creaMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("creaMandato");
			throw new BusinessException("Errore durante l'operazione creaMandato", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo creaMandato");
		}
	}

	@Override
	public void aggiornaStatoMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaStatoMandato");
		try {
			List<String> errori = new ArrayList<>();
			// 1) SINTATTICA (400): il client manda solo il RUM, quindi si valida presenza e
			// formato del RUM. Accumula la lista, decide qui il controller con size().
			if (MandatoValidation.validaAggiornamentoStato(richiestaDTO, errori).size() > 0) {
				throw new BusinessException(TipoErrore.VALIDAZIONE, String.join("; ", errori));
			} else {
				// 2) ESISTENZA: findByRum lancia EntitaNonTrovataException (404) se il RUM non
				// corrisponde a nessun mandato. Il RUM e' un UUID generato da noi,
				// impraticabile
				// da indovinare, quindi il 404 non fa da oracolo (come nell'addebito).
				begin();
				new MandatoRepository().findByRum(getSqlSession(), richiestaDTO.getRum().trim());
				// 3) REVOCA: scrive la sola colonna ID_STATO_MANDATO portandola a REVOCATO
				// (costante passata al mapper), il resto del mandato resta invariato.
				new MandatoRepository().aggiornaStato(getSqlSession(), richiestaDTO.getRum().trim(),
						StatoMandatoCostanti.REVOCATO);
				commit();
			}
		} catch (ValidazioneException eccezione) {
			log.error("errore di validazione in aggiornaStatoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaStatoMandato");
			throw eccezione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in aggiornaStatoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaStatoMandato");
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in aggiornaStatoMandato, eseguo rollback", eccezione);
			rollbackSeAttiva("aggiornaStatoMandato");
			throw new BusinessException("Errore durante l'operazione aggiornaStatoMandato", eccezione);
		} finally {
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaStatoMandato");
		}
	}

	/**
	 * RUM univoco: {@link RegexCostanti#RUM_PREFISSO} + UUID casuale. L'UNIQUE su
	 * MANDATO.RUM e' la rete di sicurezza contro la collisione (praticamente
	 * impossibile con randomUUID). Il prefisso rende il mandato riconoscibile a
	 * colpo d'occhio in log e a DB, ed e' preso dalla SORGENTE UNICA condivisa con
	 * la regex {@link RegexCostanti#RUM}: generatore e validazione non possono
	 * divergere.
	 */
	private String generaRum() {
		return RegexCostanti.RUM_PREFISSO + UUID.randomUUID();
	}
}