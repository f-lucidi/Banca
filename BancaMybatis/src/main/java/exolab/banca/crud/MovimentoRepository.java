package exolab.banca.crud;

import java.util.List;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.MovimentoMapper;
import exolab.banca.model.Movimento;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.TipoErrore;
import exolab.banca.utility.errors.EntitaNonTrovataException;

/**
 * Repository dell'entita' Movimento.
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione (la testa
 * CommonController). L'oggetto e' senza stato; lo si istanzia al volo. Solo le
 * operazioni previste: insert (create), findById (rilettura post-insert e
 * dettaglio) e findAll (estratto conto).
 */
public class MovimentoRepository {
	private static final Logger log = LogManager.getLogger(MovimentoRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private MovimentoMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(MovimentoMapper.class);
	}

	/**
	 * Lookup per id: se il movimento non esiste LANCIA EntitaNonTrovataException
	 * (404). Gli errori tecnici diventano BusinessException (500).
	 */
	public Movimento findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] findById - START, id={}", id);
		try {
			Movimento movimento = getMapper(sessione).findById(id);
			if (null == movimento) {
				log.debug("[MovimentoRepository] findById - movimento inesistente con id {}", id);
				throw new EntitaNonTrovataException("Movimento non trovato con id " + id);
			}
			return movimento;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore
			// tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del movimento con id " + id, eccezione);
		}
	}

	/**
	 * Inserisce il movimento e lo ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato.
	 */
	/**
	 * Elenco completo (estratto conto). Gli errori tecnici diventano
	 * BusinessException (500).
	 */
	public List<Movimento> findAll(SqlSession sessione) throws BusinessException {
		log.debug("[MovimentoRepository] findAll - START");
		try {
			return getMapper(sessione).findAll();
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findAll - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei movimenti", eccezione);
		}
	}

	public Movimento insert(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] insert - START, movimento={}", movimento);
		try {
			getMapper(sessione).insert(movimento);
			log.debug("[MovimentoRepository] insert - OK");
			return movimento;
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante il salvataggio del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio del movimento", eccezione);
		}
	}

	/**
	 * Apre un PAGAMENTO carta IN_ELABORAZIONE (fase 1, addebito-prima): oltre
	 * all'intento scrive il CODICE_OTP; data_scadenza (+5 min), tentativi (0) e
	 * id_stato_movimento (1) li fissa l'insert. useGeneratedKeys valorizza l'id (=
	 * il riferimento) sull'oggetto. Gemello di {@link #insert}.
	 */
	public Movimento insertInElaborazione(SqlSession sessione, Movimento movimento) throws BusinessException {
		log.debug("[MovimentoRepository] insertInElaborazione - START, movimento={}", movimento);
		try {
			getMapper(sessione).insertInElaborazione(movimento);
			log.debug("[MovimentoRepository] insertInElaborazione - OK, id={}", movimento.getId());
			return movimento;
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] insertInElaborazione - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'apertura del pagamento in elaborazione", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] insertInElaborazione - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'apertura del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * Il pagamento IN_ELABORAZIONE del titolare (per email). A DIFFERENZA di
	 * findById RITORNA null se non c'e' un pagamento in attesa: e' un esito di
	 * dominio (usato sia per l'invariante 1-pending in fase 1, sia per la
	 * conferma), non un 404. Movimento MAGRO (id, codice, tentativi). Errori
	 * tecnici -> BusinessException.
	 */
	public Movimento findInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException {
		log.debug("[MovimentoRepository] findInElaborazioneByNumeroCarta - START, numeroCarta={}", numeroCarta);
		try {
			return getMapper(sessione).findInElaborazioneByNumeroCarta(numeroCarta);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findInElaborazioneByNumeroCarta - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * BATCH scaduti-OTP: pagamenti carta IN_ELABORAZIONE con OTP scaduto. Errori
	 * tecnici -> BusinessException (500).
	 */
	public List<Movimento> findPagamentiCartaScaduti(SqlSession sessione) throws BusinessException {
		log.debug("[MovimentoRepository] findPagamentiCartaScaduti - START");
		try {
			return getMapper(sessione).findPagamentiCartaScaduti();
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] findPagamentiCartaScaduti - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero dei pagamenti carta scaduti", eccezione);
		}
	}

	/**
	 * true se il titolare (per numero carta) ha gia' un pagamento IN_ELABORAZIONE.
	 * Espone come BOOLEAN il COUNT del mapper, cosi' il controller esprime
	 * l'invariante 1-pending senza confronti su null.
	 */
	public boolean esisteInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException {
		log.debug("[MovimentoRepository] esisteInElaborazioneByNumeroCarta - START, numeroCarta={}", numeroCarta);
		try {
			// qui parte la select count a db. Se il result è > 0 torno true, else false
			return getMapper(sessione).contaInElaborazioneByNumeroCarta(numeroCarta) > 0 ? true : false;
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] esisteInElaborazioneByNumeroCarta - ERRORE", eccezione);
			throw new BusinessException("Errore durante la verifica del pagamento in elaborazione", eccezione);
		}
	}

	/**
	 * Incrementa di 1 i tentativi del movimento (codice OTP errato). Non possiede
	 * la sessione, la riceve dal chiamante che ha aperto la transazione.
	 */
	public void incrementaTentativi(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[MovimentoRepository] incrementaTentativi - START, id={}", id);
		try {
			getMapper(sessione).incrementaTentativi(id);
			log.debug("[MovimentoRepository] incrementaTentativi - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] incrementaTentativi - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'incremento dei tentativi", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] incrementaTentativi - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'incremento dei tentativi", eccezione);
		}
	}

	/**
	 * Aggiorna il SOLO stato del movimento (CONFERMATO a conferma riuscita,
	 * RIFIUTATO a tentativi esauriti, SCADUTO da scheduler). Non possiede la
	 * sessione, la riceve dal chiamante che ha aperto la transazione.
	 */
	public void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("[MovimentoRepository] aggiornaStato - START, id={}, idStato={}", id, idStato);
		try {
			getMapper(sessione).aggiornaStato(id, idStato);
			log.debug("[MovimentoRepository] aggiornaStato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] aggiornaStato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'aggiornamento dello stato del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] aggiornaStato - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'aggiornamento dello stato del movimento", eccezione);
		}
	}

	/**
	 * Tetto tentativi: incremento + passaggio di stato (RIFIUTATO) in un SOLO
	 * update. Non possiede la sessione, la riceve dal chiamante che ha aperto la
	 * transazione.
	 */
	public void incrementaTentativiEAggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException {
		log.debug("[MovimentoRepository] incrementaTentativiEAggiornaStato - START, id={}, idStato={}", id, idStato);
		try {
			getMapper(sessione).incrementaTentativiEAggiornaStato(id, idStato);
			log.debug("[MovimentoRepository] incrementaTentativiEAggiornaStato - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] incrementaTentativiEAggiornaStato - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'incremento dei tentativi con passaggio di stato", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] incrementaTentativiEAggiornaStato - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'incremento dei tentativi con passaggio di stato", eccezione);
		}
	}

	/**
	 * Cancella il movimento per id. Non possiede la sessione, la riceve dal
	 * chiamante che ha aperto la transazione.
	 */
	public void deleteMovimento(SqlSession sessione, Integer idMovimento) throws BusinessException {
		log.debug("[MovimentoRepository] deleteMovimento - START, id={}", idMovimento);
		try {
			getMapper(sessione).deleteMovimento(idMovimento);
			log.debug("[MovimentoRepository] deleteMovimento - OK");
		} catch (PersistenceException eccezione) {
			log.error("[MovimentoRepository] deleteMovimento - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante l'eliminazione del movimento", eccezione);
		} catch (Exception eccezione) {
			log.error("[MovimentoRepository] deleteMovimento - ERRORE", eccezione);
			throw new BusinessException("Errore durante l'eliminazione del movimento", eccezione);
		}
	}

}
