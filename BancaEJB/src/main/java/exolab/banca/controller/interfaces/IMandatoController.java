package exolab.banca.controller.interfaces;

import javax.ejb.Local;

import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.MandatoController}.
 *
 * La inietta {@code MandatoApiImpl}. Espone gli AUTONOMI del mandato: creaMandato
 * (verifica la carta e crea il mandato in un'unica transazione, rispondendo col
 * RUM) e aggiornaStatoMandato (REVOCA il mandato individuato dal solo RUM). Sia la
 * sottoscrizione sia la revoca ricevono il fat {@link PagamentoRequestDTO}. La
 * lettura del mandato (findByRum) resta nel repository, usata dall'addebito
 * (orchestrato dalla testa CommonController), e non passa da qui.
 */
@Local
public interface IMandatoController {

	MandatoResponseDTO creaMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException;

	void aggiornaStatoMandato(PagamentoRequestDTO richiestaDTO) throws BusinessException;
}
