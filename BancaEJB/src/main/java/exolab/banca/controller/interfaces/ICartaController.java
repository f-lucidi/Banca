package exolab.banca.controller.interfaces;

import javax.ejb.Local;

import exolab.banca.utility.dto.CartaRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.CartaController}.
 *
 * La inietta {@code CartaApiImpl}. Espone il solo AUTONOMO creaCarta: crea la carta
 * e la associa al conto (CONTO.ID_CARTA) in un'unica transazione. La lettura della
 * carta (findById/findByNumeroCarta) resta nel repository, usata dal pagamento con
 * carta, e non passa da qui.
 */
@Local
public interface ICartaController {

	void creaCarta(CartaRequestDTO richiestaCartaDTO) throws BusinessException;
}
