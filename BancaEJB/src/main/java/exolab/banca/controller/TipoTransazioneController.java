package exolab.banca.controller;

import exolab.banca.controller.interfaces.ITipoTransazioneController;
import java.util.List;


import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.crud.SqlSessionHandler;
import exolab.banca.crud.TipoTransazioneRepository;
import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;

/**
 * Logica di business sui TipoTransazione. TENTACOLO di sola lettura.
 *
 * Ha solo metodi INTERNI (SqlSession come primo parametro, sulla sessione di chi
 * chiama), usati dalla testa {@link CommonController}: {@link #findByDescrizione}
 * (risolve il tipo dalla descrizione in ogni gamba del pagamento) e {@link #findAll}
 * (tipi della dashboard cliente). NON ha piu' metodi AUTONOMI: l'endpoint
 * getAllTipiTransazione e la sua risorsa REST sono stati rimossi.
 */
@Stateful
public class TipoTransazioneController extends SqlSessionHandler implements ITipoTransazioneController {
	private static final Logger log = LogManager.getLogger(TipoTransazioneController.class);

	/** INTERNO: sessione di chi chiama. */
	public List<TipoTransazione> findAll(SqlSession sessione) throws BusinessException {
		log.debug("inizio metodo findAll");
		try {
			List<TipoTransazione> listaTipiTransazione = new TipoTransazioneRepository().findAll(sessione);
			log.debug("trovati {}", listaTipiTransazione);
			log.debug("uscita dal metodo findAll");
			return listaTipiTransazione;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findAll", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findAll", eccezione);
			throw new BusinessException("Errore durante il recupero dei tipi transazione", eccezione);
		} 
	}

	/**
	 * Lookup per DESCRIZIONE: lo usa l'orchestrazione del BONIFICO nella testa per
	 * risolvere BONIFICO_USCITA e BONIFICO_ENTRATA nei rispettivi id, senza farsi
	 * passare numeri magici dal client.
	 */
	public TipoTransazione findByDescrizione(SqlSession sessione, String descrizione) throws BusinessException {
		log.debug("inizio metodo findByDescrizione, descrizione={}", descrizione);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository().findByDescrizione(sessione,
					descrizione);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findByDescrizione", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findByDescrizione", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione", eccezione);
		} finally {
			log.debug("uscita dal metodo findByDescrizione");
		}
	}

	public TipoTransazione findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo findById, id={}", id);
		try {
			TipoTransazione tipoTransazioneTrovato = new TipoTransazioneRepository().findById(sessione, id);
			log.debug("trovato {}", tipoTransazioneTrovato);
			return tipoTransazioneTrovato;
		} catch (BusinessException eccezione) {
			log.error("errore di business in findById", eccezione);
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("errore inatteso in findById", eccezione);
			throw new BusinessException("Errore durante il recupero del tipo transazione", eccezione);
		} finally {
			log.debug("uscita dal metodo findById");
		}
	}
}
