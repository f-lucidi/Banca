package exolab.banca.controller.interfaces;

import javax.ejb.Local;

import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.MandatoController}.
 *
 * La inietta {@code MandatoApiImpl}. Espone la sola REVOCA del mandato
 * (aggiornaStatoMandato), individuata dal solo RUM nel fat {@link PagamentoRequestDTO}.
 * La SOTTOSCRIZIONE e' passata al flusso del pagamento carta (prima rata + OTP), quindi
 * non e' piu' qui. La lettura del mandato (findByRum) resta nel repository, usata
 * dall'addebito (orchestrato dalla testa CommonController), e non passa da qui.
 */
@Local
public interface IMandatoController {

	void aggiornaStatoMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException;
}
