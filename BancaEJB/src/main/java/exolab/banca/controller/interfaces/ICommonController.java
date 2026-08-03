package exolab.banca.controller.interfaces;

import javax.ejb.Local;

import exolab.banca.utility.dto.DashboardResponseDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.PagamentoRequestDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.CommonController}, come le interfacce dei tentacoli
 * (es. {@link IContoController}).
 *
 * A differenza dei tentacoli, {@code CommonController} e' la TESTA: non ha una
 * meta' AUTONOMA e una INTERNA, e' tutta orchestrazione esposta - le operazioni
 * cross-controller sui Movimenti, sullo STATO di Utente+Conti e la lettura della
 * Dashboard. La iniettano {@code UtenteApiImpl} (disattivaUtente, riattivaUtente),
 * {@code MovimentoApiImpl} (creaMovimento, eseguiBonifico, eliminaMovimento) e
 * {@code DashboardApiImpl} (getDashboard).
 */
@Local
public interface ICommonController {

	void disattivaUtente(Integer id, String emailChiamante) throws BusinessException;

	void riattivaUtente(Integer id, String emailChiamante) throws BusinessException;

	MovimentoResponseDTO creaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException;

	MovimentoResponseDTO eseguiPagamento(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException;

	void eliminaMovimento(Integer id, String emailChiamante) throws BusinessException;

	DashboardResponseDTO getDashboard(String emailChiamante, Integer offset, Integer limite) throws BusinessException;
}
