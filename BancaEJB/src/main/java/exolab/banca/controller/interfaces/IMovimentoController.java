package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.MovimentoController}. Come {@link IContoController}:
 * AUTONOMI e INTERNI insieme.
 *
 * La iniettano {@code MovimentoApiImpl} (gli AUTONOMI: getAllMovimenti,
 * getMovimentoById) e {@link exolab.banca.controller.CommonController} (gli INTERNI: registra,
 * caricaPerStorno, rimuovi). caricaPerId e findAll erano usati solo dalle teste
 * getMovimentoById/getAllMovimenti e sono stati inlinati la' dentro.
 */
@Local
public interface IMovimentoController {

	List<MovimentoResponseDTO> getAllMovimenti(String emailChiamante) throws BusinessException;

	MovimentoResponseDTO getMovimentoById(Integer id, String emailChiamante) throws BusinessException;

	Movimento registra(SqlSession sessione, MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException;

	Movimento caricaPerStorno(SqlSession sessione, Integer id) throws BusinessException;

	void rimuovi(SqlSession sessione, Integer id) throws BusinessException;
}
