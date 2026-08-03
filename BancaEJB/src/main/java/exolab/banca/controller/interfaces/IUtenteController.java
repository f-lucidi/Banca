package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.utility.dto.UtenteRequestDTO;
import exolab.banca.utility.dto.UtenteResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.UtenteController}. Come {@link IContoController}:
 * AUTONOMI e INTERNI insieme.
 *
 * La iniettano {@code UtenteApiImpl} (gli AUTONOMI: login, creaUtente, aggiornaUtente)
 * e {@link exolab.banca.controller.CommonController} (gli INTERNI aggiornaStato, per la cascata di
 * disattivaUtente/riattivaUtente, e findPaginaUtenti, per la dashboard).
 */
@Local
public interface IUtenteController {

	UtenteResponseDTO login(String email, String password) throws BusinessException;

	UtenteResponseDTO creaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException;

	UtenteResponseDTO aggiornaUtente(UtenteRequestDTO richiestaUtenteDTO) throws BusinessException;

	void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException;

	List<UtenteResponseDTO> findPaginaUtenti(SqlSession sessione, Integer offset, Integer limite)
			throws BusinessException;

	Integer contaUtenti(SqlSession sessione) throws BusinessException;

	UtenteResponseDTO findById(SqlSession sessione, Integer id) throws BusinessException;

//	UtenteResponseDTO login(SqlSession sessione, String email, String password) throws BusinessException;
}
