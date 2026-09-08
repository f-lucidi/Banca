package exolab.banca.controller;

import java.util.ArrayList;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.concurrency.LockManager;
import exolab.banca.controller.interfaces.IMandatoController;
import exolab.banca.controller.validations.MandatoValidation;
import exolab.banca.crud.MandatoRepository;
import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.utility.constants.StatoMandatoCostanti;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sui Mandati. TENTACOLO AUTONOMO: possiede la sessione
 * (begin/commit) ed e' MandatoApiImpl a iniettarlo.
 *
 * La SOTTOSCRIZIONE del mandato NON sta piu' qui: e' passata al flusso del pagamento
 * carta (CommonController.iniziaSottoscrizione + il ramo RID di confermaPagamentoCarta),
 * perche' ora la prima rata e' addebitata e verificata via OTP come un pagamento. Qui
 * resta la sola REVOCA (aggiornaStatoMandato), individuata dal RUM.
 */
@Stateful
public class MandatoController extends SqlSessionHandler implements IMandatoController {
	private static final Logger log = LogManager.getLogger(MandatoController.class);

	@Override
	public void aggiornaStatoMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException {
		log.debug("inizio metodo aggiornaStatoMandato");
		new LockManager().eseguiLockConTimeout(); // lock esclusivo (JVM+DB): in attesa (max 30s) se gira il batch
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
			new LockManager().rilasciaLock();
			chiudiInSicurezza();
			log.debug("uscita dal metodo aggiornaStatoMandato");
		}
	}
}
