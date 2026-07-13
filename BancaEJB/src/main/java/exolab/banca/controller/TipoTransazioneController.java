package exolab.banca.controller;

import java.util.List;

import javax.ejb.Stateful;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;

/**
 * Logica di business sui TipoTransazione. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: riceve la sessione
 * dalla testa (via {@code impostaSessione}) e ci lavora con {@code getSqlSession()},
 * senza gestire la transazione. Le eccezioni risalgono intatte alla testa.
 */
@Stateful
public class TipoTransazioneController extends SqlSessionHandler {
	private static final Logger log = LogManager.getLogger(TipoTransazioneController.class);

	public List<TipoTransazione> findAll() throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<TipoTransazione> listaTipiTransazione = new TipoTransazioneRepository(getSqlSession()).findAll();
			log.debug("trovati {}", listaTipiTransazione);
			return listaTipiTransazione;
		} finally {
			log.debug("uscita dal metodo findAll");
		}
	}

	public TipoTransazione findById(Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository(getSqlSession()).findById(id);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
