package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.MovimentoRequestDTO;
import exolab.banca.utility.dto.MovimentoResponseDTO;
import exolab.banca.utility.dto.MovimentoRigaResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.MovimentoController}. Come {@link IContoController}:
 * AUTONOMI e INTERNI insieme.
 *
 * La iniettano {@code MovimentoApiImpl} (gli AUTONOMI: getAllMovimenti,
 * getMovimentoById) e {@link exolab.banca.controller.CommonController} (l'INTERNO salvaMovimento).
 * caricaPerId e findAll erano usati solo dalle teste getMovimentoById/getAllMovimenti e
 * sono stati inlinati la' dentro.
 */
@Local
public interface IMovimentoController {

	List<MovimentoRigaResponseDTO> getAllMovimenti(String codiceAccount, String emailChiamante) throws BusinessException;

	MovimentoResponseDTO getMovimentoById(Integer id, String codiceAccount, String emailChiamante) throws BusinessException;

	Movimento salvaMovimento(SqlSession sessione, MovimentoRequestDTO richiestaMovimentoDTO) throws BusinessException;

	boolean esisteInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException;

	Movimento insertInElaborazione(SqlSession sessione, Movimento movimento) throws BusinessException;

	Movimento caricaPerId(SqlSession sessione, Integer id) throws BusinessException;

	Movimento findInElaborazioneByNumeroCarta(SqlSession sessione, String numeroCarta) throws BusinessException;

	List<Movimento> findPagamentiCartaScaduti(SqlSession sessione) throws BusinessException;

	void incrementaTentativi(SqlSession sessione, Integer id) throws BusinessException;

	void aggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException;

	void incrementaTentativiEAggiornaStato(SqlSession sessione, Integer id, Integer idStato) throws BusinessException;

	void deleteMovimento(SqlSession sessione, Integer idMovimento) throws BusinessException;
}
