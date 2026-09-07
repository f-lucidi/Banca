package exolab.banca.rest.endpoints;

import exolab.banca.rest.interfaces.DashboardApi;

import java.net.HttpURLConnection;
import java.util.List;

import javax.inject.Inject;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.interfaces.ICommonController;
import exolab.banca.controller.interfaces.IContoController;
import exolab.banca.utility.dto.ChiamanteRequestDTO;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.dto.DashboardResponseDTO;
import javax.ws.rs.core.Response;
import exolab.banca.utility.errors.BusinessException;

/**
 * Implementazione dell'endpoint della Dashboard.
 *
 * Come gli altri ApiImpl: parla DTO e mappa il TipoErrore sui codici HTTP.
 * ACCESSO_NEGATO -> 403, VALIDAZIONE -> 400, TECNICO -> 500,
 * eccezione imprevista -> 500 generico. Niente 409: qui non si scrive nulla.
 *
 * Il 404 c'e' solo su getContiByUtente, che un id in ingresso ce l'ha; getDashboard non
 * cerca niente per chiave e quel caso non ce l'ha.
 */
public class DashboardApiImpl implements DashboardApi {
	private static final Logger log = LogManager.getLogger(DashboardApiImpl.class);

	// la dashboard attinge a tre tentacoli (Utente, Conto, TipoTransazione):
	// e' un'orchestrazione cross-aggregato, quindi passa dalla testa
	@Inject
	private ICommonController commonController;

	// i conti di un utente sono UN aggregato solo: tentacolo autonomo, non la testa.
	// Due controller iniettati nello stesso ApiImpl come in MovimentoApiImpl - il path
	// REST li tiene insieme, il layering no
	@Inject
	private IContoController contoController;

	@Override
	public Response getDashboard(Integer offset, Integer limite, ChiamanteRequestDTO richiestaChiamanteDTO) {
		String codiceAccount = richiestaChiamanteDTO.getCodiceAccount();
		String emailChiamante = richiestaChiamanteDTO.getEmailChiamante();
		log.debug("inizio metodo getDashboard in DashboardApiImpl, emailChiamante={}, offset={}, limite={}",
				emailChiamante, offset, limite);
		try {
			DashboardResponseDTO dashboard = commonController.getDashboard(codiceAccount, emailChiamante, offset, limite);
			return CostruttoreRisposta.build(dashboard, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}

	@Override
	public Response getContiByUtente(ContoRequestDTO richiestaContoDTO) {
		log.debug("inizio metodo getContiByUtente in DashboardApiImpl, idUtente={}", richiestaContoDTO.getIdUtente());
		try {
			List<ContoResponseDTO> contiTrovati = contoController.getContiByUtente(richiestaContoDTO.getIdUtente(),
					richiestaContoDTO.getCodiceAccount(), richiestaContoDTO.getEmailChiamante());
			return CostruttoreRisposta.build(contiTrovati, HttpURLConnection.HTTP_OK);
		} catch (BusinessException eccezione) {
			return CostruttoreRisposta.buildRisposta(eccezione.getMessage(), eccezione.getTipo().getStatusCode());
		} catch (Exception eccezione) {
			return CostruttoreRisposta.buildRisposta("errore lato server", HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}
