package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;

/**
 * Logica di business sui TipoTransazione. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: NON possiede la
 * sessione ne' la transazione. La {@link SqlSession} gli arriva come PARAMETRO dai
 * metodi (aperta e governata dalla testa) e viene solo girata ai repository statici.
 */
@Stateful
public class TipoTransazioneController {
	private static final Logger log = LogManager.getLogger(TipoTransazioneController.class);

	public List<TipoTransazione> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<TipoTransazione> listaTipiTransazione = new TipoTransazioneRepository().findAll(sessione);
			log.debug("trovati {}", listaTipiTransazione);
			return listaTipiTransazione;
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	public TipoTransazione findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository().findById(sessione, id);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
