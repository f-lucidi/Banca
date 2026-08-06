package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.model.TipoTransazione;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.TipoTransazioneController}, come {@link IContoController}.
 *
 * La inietta {@link exolab.banca.controller.CommonController}: gli INTERNI findByDescrizione (per
 * risolvere il tipo dalla sua descrizione in ogni gamba del pagamento) e findAll (per i tipi
 * nella dashboard cliente).
 */
@Local
public interface ITipoTransazioneController {

	List<TipoTransazione> findAll(SqlSession sessione) throws BusinessException;

	TipoTransazione findByDescrizione(SqlSession sessione, String descrizione) throws BusinessException;

	TipoTransazione findById(SqlSession sessione, Integer id) throws BusinessException;
}
