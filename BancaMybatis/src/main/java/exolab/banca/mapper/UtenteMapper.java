package exolab.banca.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.Chiamante;
import exolab.banca.model.Utente;

/**
 * Mapper MyBatis dell'entita' Utente.
 * Le 5 firme CRUD sono collegate agli id delle query in utente.xml
 * (namespace = exolab.banca.mapper.UtenteMapper).
 */
public interface UtenteMapper {

	void insert(Utente utente);

	void update(Utente utente);

	/**
	 * Aggiorna il SOLO stato dell'utente. E' l'UNICO punto in cui la colonna ID_STATO
	 * viene scritta: insert/update dell'utente la escludono. Lo usano disattivaUtente e
	 * riattivaUtente. Due parametri scalari -> @Param obbligatorio.
	 */
	void aggiornaStato(@Param("id") Integer id, @Param("idStato") Integer idStato);

	Utente findById(Integer id);

	List<Utente> findAll();

	// lookup per email (login): un solo parametro scalare -> #{email} nell'XML,
	// nessun @Param necessario. Ritorna l'utente o null se l'email non esiste.
	Utente findByEmail(String email);

	// lookup per cf: come findByEmail, ritorna l'utente o null. Serve alla validazione
	// per rifiutare un cf gia' registrato (CF e' UNIQUE sul DB).
	Utente findByCf(String cf);

	// IDENTIFICAZIONE del chiamante per codice account, con congruenza dell'email nel
	// WHERE (codice_account = ? AND email = ?): la riga esce solo se i due identificatori
	// coincidono, altrimenti null (opaco). Proietta il SOLO Chiamante (id, ruolo, stato),
	// non tutto l'Utente: niente PII/password. Due parametri scalari -> @Param obbligatorio.
	Chiamante findChiamanteByCodiceAccountEmail(@Param("codiceAccount") String codiceAccount,
			@Param("email") String email);
}
