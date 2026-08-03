package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.model.Ruolo;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.RuoloController}, come {@link IContoController}.
 *
 * RuoloController e' di sola lettura (nessuna scrittura, nessun begin/commit):
 * la iniettano {@code RuoloApiImpl} (l'AUTONOMO getAllRuoli) e, se in futuro un
 * altro tentacolo avesse bisogno di risolvere un ruolo per id, l'INTERNO findById.
 */
@Local
public interface IRuoloController {

	List<Ruolo> getAllRuoli(String emailChiamante) throws BusinessException;

	Ruolo findById(SqlSession sessione, Integer id) throws BusinessException;
}
