package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.DashboardMapper;
import exolab.banca.model.Utente;
import exolab.banca.utility.errors.BusinessException;

/**
 * Repository della dashboard.
 *
 * Come gli altri NON possiede la SqlSession: la sessione arriva come PARAMETRO da chi
 * ha aperto la transazione (la testa CommonController), e l'oggetto e' senza stato -
 * lo si istanzia al volo.
 *
 * Qui pero' ci sono SOLE LETTURE, quindi niente PersistenceException da tradurre in
 * VIOLAZIONE_VINCOLO: gli errori tecnici diventano tutti BusinessException
 * (500). Nessun metodo lancia EntitaNonTrovataException - una lista vuota e' un
 * risultato legittimo, non un 404.
 */
public class DashboardRepository {
	private static final Logger log = LogManager.getLogger(DashboardRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private DashboardMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(DashboardMapper.class);
	}

	/**
	 * Una PAGINA di utenti, ciascuno con {@code numeroConti} valorizzato. E' la lettura
	 * che regge la dashboard dell'operatore: un solo giro a DB, e limitato alle righe
	 * che si vedono davvero.
	 *
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public List<Utente> findPaginaUtenti(SqlSession sessione, Integer offset, Integer limite)
			throws BusinessException {
		log.debug("[DashboardRepository] findPaginaUtenti - START, offset={}, limite={}", offset, limite);
		try {
			return getMapper(sessione).findPaginaUtenti(offset, limite);
		} catch (Exception eccezione) {
			log.error("[DashboardRepository] findPaginaUtenti - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero della pagina di utenti", eccezione);
		}
	}

	/**
	 * Quanti utenti in tutto, a prescindere dalla pagina. Va insieme a
	 * {@link #findPaginaUtenti}: senza, chi riceve la pagina non sa quante altre ce ne
	 * sono.
	 */
	public Integer contaUtenti(SqlSession sessione) throws BusinessException {
		log.debug("[DashboardRepository] contaUtenti - START");
		try {
			return getMapper(sessione).contaUtenti();
		} catch (Exception eccezione) {
			log.error("[DashboardRepository] contaUtenti - ERRORE", eccezione);
			throw new BusinessException("Errore durante il conteggio degli utenti", eccezione);
		}
	}

}
