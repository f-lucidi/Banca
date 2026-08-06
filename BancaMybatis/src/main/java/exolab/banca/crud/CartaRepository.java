package exolab.banca.crud;

import java.util.Optional;

import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.mapper.CartaMapper;
import exolab.banca.model.Carta;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.EntitaNonTrovataException;
import exolab.banca.utility.errors.TipoErrore;

/**
 * Repository dell'entita' Carta (sola lettura per id).
 *
 * NON possiede la SqlSession: NON e' piu' un campo. La sessione arriva come
 * PARAMETRO ai metodi da chi ha aperto la transazione. Non esiste piu' un CRUD
 * standalone della Carta: l'unico uso residuo e' la verifica di esistenza in
 * fase di apertura conto (ContoValidation), che chiama findById.
 */
public class CartaRepository {
	private static final Logger log = LogManager.getLogger(CartaRepository.class);

	// recupera il mapper dalla sessione passata dal chiamante
	private CartaMapper getMapper(SqlSession sessione) {
		return sessione.getMapper(CartaMapper.class);
	}

	/**
	 * Lookup per id: se la carta non esiste LANCIA EntitaNonTrovataException (404).
	 * Gli errori tecnici diventano BusinessException (500).
	 */
	public Carta findById(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("[CartaRepository] findById - START, id={}", id);
		try {
			Carta carta = getMapper(sessione).findById(id);
			if (null == carta) {
				log.debug("[CartaRepository] findById - carta inesistente con id {}", id);
				throw new EntitaNonTrovataException("Carta non trovata con id " + id);
			}
			return carta;
		} catch (BusinessException eccezione) {
			// EntitaNonTrovataException (404) rilanciata intatta, non trattata come errore
			// tecnico
			throw eccezione;
		} catch (Exception eccezione) {
			log.error("[CartaRepository] findById - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero della carta con id " + id, eccezione);
		}
	}

	/**
	 * Lookup per NUMERO carta, entrypoint del pagamento con carta. A differenza di
	 * {@link #findById}, sul non trovato NON lancia 404 e NON ritorna null: ritorna
	 * un {@link Optional} VUOTO. "Carta inesistente" fa parte dell'esito OPACO
	 * delle credenziali - la testa fa orElseThrow con "dati carta non validi",
	 * identico a pin/cvv errati, per non rivelare quali numeri carta esistono. Gli
	 * errori tecnici diventano BusinessException (500). Il numero carta NON si
	 * logga (dato sensibile).
	 */
	public Optional<Carta> findByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException {
		log.debug("[CartaRepository] findByNumeroCarta - START");
		try {
			// Returns an Optional describing the given value, if non-null , otherwise
			// returns an empty Optional.
			// wrappa il null in un oggetto Optional, per avere una gestione che eviti i NPE
			// e non dare un 404 come fanno gli altri metodi per evitare di rivelare ciò che
			// non voglio, ovvero
			// che la carta non esista
			return Optional.ofNullable(getMapper(sessione).findByNumeroCarta(numeroCarta));
		} catch (Exception eccezione) {
			log.error("[CartaRepository] findByNumeroCarta - ERRORE", eccezione);
			throw new BusinessException("Errore durante il recupero della carta", eccezione);
		}
	}

	/**
	 * Inserisce la carta e la ritorna. Con useGeneratedKeys nel mapper XML l'id
	 * generato viene valorizzato sull'oggetto passato (serve al chiamante per
	 * scriverlo su CONTO.ID_CARTA). NUMERO_CARTA e' UNIQUE: un duplicato diventa
	 * PersistenceException -> VIOLAZIONE_VINCOLO (409). Il numero carta NON si logga
	 * (dato sensibile).
	 */
	public Carta insert(SqlSession sessione, Carta carta) throws BusinessException {
		log.debug("[CartaRepository] insert - START");
		try {
			getMapper(sessione).insert(carta);
			log.debug("[CartaRepository] insert - OK, id={}", carta.getId());
			return carta;
		} catch (PersistenceException eccezione) {
			log.error("[CartaRepository] insert - VINCOLO", eccezione);
			throw new BusinessException(TipoErrore.VIOLAZIONE_VINCOLO,
					"Violazione di vincolo durante il salvataggio della carta", eccezione);
		} catch (Exception eccezione) {
			log.error("[CartaRepository] insert - ERRORE", eccezione);
			throw new BusinessException("Errore durante il salvataggio della carta", eccezione);
		}
	}
}
