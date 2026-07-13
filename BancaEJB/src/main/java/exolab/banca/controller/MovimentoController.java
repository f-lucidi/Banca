package exolab.banca.controller;

import java.time.LocalDateTime;
import java.util.List;

import javax.ejb.Stateful;

import org.apache.ibatis.session.SqlSession;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.controller.converter.MovimentoConverter;
import exolab.banca.controller.validations.MovimentoValidation;
import exolab.banca.crud.MovimentoRepository;
import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.errors.ValidazioneException;

/**
 * Logica di business sui Movimenti. TENTACOLO del polipo.
 *
 * EJB @Stateful iniettato nella testa {@link CommonController}: NON possiede la
 * sessione ne' la transazione. La {@link SqlSession} gli arriva come PARAMETRO dai
 * metodi (aperta e governata dalla testa) e viene solo girata ai repository statici.
 * Qui vivono le operazioni PROPRIE del movimento; l'effetto sul saldo del conto lo
 * applica il {@link ContoController} (altro tentacolo), coordinato dalla testa. Per
 * abilitare l'orchestrazione, la create e' spezzata in {@link #registra} (inserisce e
 * rilegge l'aggregato) e la delete in {@link #caricaPerStorno} + {@link #rimuovi}.
 */
@Stateful
public class MovimentoController {
	private static final Logger log = LogManager.getLogger(MovimentoController.class);

	/**
	 * REGISTRA il movimento (senza toccare il saldo): valida (strutturale + esistenza
	 * conto/tipo), converte, valorizza la dataMovimento (now(), decisa dal server),
	 * inserisce e RILEGGE l'aggregato. Ritorna l'entity Movimento con dentro conto (saldo
	 * attuale) e tipoTransazione (descrizione), cosi' la testa puo' far applicare il saldo
	 * al {@link ContoController}. NIENTE commit.
	 */
	public Movimento registra(SqlSession sessione, MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException {
		log.debug("inizio metodo registra, dto={}", richiestaMovimentoDTO);
		try {
			// 1) validazione strutturale (idConto, idTipoTransazione, importo>0, causale)
			List<String> erroriValidazione = MovimentoValidation.validaMovimento(richiestaMovimentoDTO);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 2) validazione sostanziale: esistenza a DB di conto e tipoTransazione
			erroriValidazione = MovimentoValidation.validaSostanziale(richiestaMovimentoDTO, sessione);
			if (null != erroriValidazione) {
				throw new ValidazioneException(String.join("; ", erroriValidazione));
			}
			// 3) inserisco il movimento (scheletri conto/tipo con solo id); la data la decide il SERVER
			Movimento movimentoDaInserire = MovimentoConverter.convertiRichiestaInMovimento(richiestaMovimentoDTO);
			movimentoDaInserire.setDataMovimento(LocalDateTime.now());
			new MovimentoRepository().insert(sessione, movimentoDaInserire);
			// 4) rileggo l'aggregato: porta dentro conto (con saldo) e tipoTransazione (con descrizione)
			Movimento movimentoInserito = new MovimentoRepository().findById(sessione, movimentoDaInserire.getId());
			log.debug("registrato {}", movimentoInserito);
			return movimentoInserito;
		} finally {
			log.debug("uscita dal metodo registra");
		}
	}

	/**
	 * Carica l'aggregato Movimento per lo STORNO (delete): rilegge il movimento (404 se
	 * manca) con dentro conto (saldo) e tipoTransazione (descrizione), cosi' la testa puo'
	 * far calcolare al {@link ContoController} il saldo post-storno prima di eliminare.
	 */
	public Movimento caricaPerStorno(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo caricaPerStorno, id={}", id);
		try {
			Movimento movimento = new MovimentoRepository().findById(sessione, id);
			log.debug("caricato per storno {}", movimento);
			return movimento;
		} finally {
			log.debug("uscita dal metodo caricaPerStorno");
		}
	}

	/**
	 * Elimina la riga del movimento (senza toccare il saldo): lo storno del saldo lo
	 * applica prima la testa (via {@link ContoController}), nella stessa transazione.
	 * NIENTE commit.
	 */
	public void rimuovi(SqlSession sessione, Integer id) throws BusinessException {
		log.debug("inizio metodo rimuovi, id={}", id);
		try {
			new MovimentoRepository().delete(sessione, id);
			log.debug("rimosso movimento con id {}", id);
		} finally {
			log.debug("uscita dal metodo rimuovi");
		}
	}
}
