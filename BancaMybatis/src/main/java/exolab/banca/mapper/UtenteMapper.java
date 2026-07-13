package exolab.banca.mapper;

import java.util.List;

import exolab.banca.model.Utente;

/**
 * Mapper MyBatis dell'entita' Utente.
 * Le 5 firme CRUD sono collegate agli id delle query in utente.xml
 * (namespace = exolab.banca.mapper.UtenteMapper).
 */
public interface UtenteMapper {

	void insert(Utente utente);

	void update(Utente utente);

	void delete(Integer id);

	Utente findById(Integer id);

	List<Utente> findAll();

	// lookup per email (login): un solo parametro scalare -> #{email} nell'XML,
	// nessun @Param necessario. Ritorna l'utente o null se l'email non esiste.
	Utente findByEmail(String email);
}
