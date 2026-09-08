package exolab.banca.controller.interfaces;

import javax.ejb.Local;

import exolab.banca.utility.dto.DashboardResponseDTO;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.MandatoResponseDTO;
import exolab.banca.utility.dto.PagamentoCartaConfermaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaRequestDTO;
import exolab.banca.utility.dto.PagamentoCartaResponseDTO;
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
 * {@code MovimentoApiImpl} (creaMovimento, eseguiBonifico), {@code DashboardApiImpl}
 * (getDashboard) e {@code PagamentoCartaApiImpl} (iniziaPagamentoCarta).
 */
@Local
public interface ICommonController {

	void disattivaUtente(Integer id, String codiceAccount, String emailChiamante) throws BusinessException;

	void riattivaUtente(Integer id, String codiceAccount, String emailChiamante) throws BusinessException;

	MovimentoResponseDTO creaMovimento(MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException;

	Object eseguiPagamento(PagamentoRequestDTO richiestaPagamentoDTO) throws BusinessException;

	DashboardResponseDTO getDashboard(String codiceAccount, String emailChiamante, Integer offset, Integer limite) throws BusinessException;

	PagamentoCartaResponseDTO iniziaPagamentoCarta(PagamentoCartaRequestDTO richiestaPagamentoCartaDTO) throws BusinessException;

	MandatoResponseDTO confermaPagamentoCarta(PagamentoCartaConfermaRequestDTO richiestaConfermaPagamento)
			throws BusinessException;

	/**
	 * BATCH dello scheduler: annulla i pagamenti carta rimasti IN_ELABORAZIONE con
	 * OTP scaduto (riaccredito + delete). Gira sotto WRITE lock, in mutua esclusione
	 * con i pagamenti (che prendono il READ lock). Ritorna quanti ne ha annullati.
	 */
	int annullaPagamentiCartaScaduti() throws BusinessException;
}
