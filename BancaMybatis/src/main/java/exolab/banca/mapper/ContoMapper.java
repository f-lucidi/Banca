package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Conto;

/**
 * Mapper MyBatis dell'entita' Conto.
 * Le 5 firme CRUD sono collegate agli id delle query in conto.xml
 * (namespace = exolab.banca.mapper.ContoMapper).
 */
public interface ContoMapper {

	void insert(Conto conto);

	void update(Conto conto);

	/**
	 * Aggiorna il SOLO saldo del conto (id + saldo dell'oggetto passato). E' l'UNICO
	 * punto in cui la colonna SALDO viene scritta: insert/update del conto la escludono.
	 * Lo usano i Movimenti per applicare/stornare l'effetto sul saldo.
	 */
	void aggiornaSaldo(Conto conto);

	void delete(Integer id);

	Conto findById(Integer id);

	List<Conto> findAll();
}
