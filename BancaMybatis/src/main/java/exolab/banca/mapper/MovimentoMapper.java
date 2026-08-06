package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Movimento;

/**
 * Mapper MyBatis dell'entita' Movimento.
 * Solo le operazioni previste dai casi d'uso: insert (create), findById (rilettura
 * post-insert e dettaglio) e findAll (estratto conto).
 * (namespace = exolab.banca.mapper.MovimentoMapper).
 */
public interface MovimentoMapper {

	void insert(Movimento movimento);

	Movimento findById(Integer id);

	/** Elenco completo: lo screma poi il controller (l'operatore vede tutto, il cliente i propri). */
	List<Movimento> findAll();
}
