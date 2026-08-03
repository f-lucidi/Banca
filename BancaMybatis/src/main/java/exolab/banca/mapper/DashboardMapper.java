package exolab.banca.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;

import exolab.banca.model.Utente;

/**
 * Mapper MyBatis della dashboard. Non ha un'entita' propria - la dashboard non e' una
 * tabella - e per questo, a differenza degli altri mapper, non espone le firme CRUD:
 * qui c'e' una sola LETTURA, collegata all'id della query in dashboard.xml
 * (namespace = exolab.banca.mapper.DashboardMapper).
 */
public interface DashboardMapper {

	/**
	 * UNA PAGINA di utenti, ciascuno con il conteggio dei suoi conti valorizzato in
	 * {@code Utente.numeroConti} (chiusi compresi, 0 se non ne ha).
	 *
	 * E' la query che permette alla dashboard dell'operatore di NON caricare i conti di
	 * tutti al mount: del singolo utente basta sapere quanti ne ha, e i conti veri si
	 * chiedono quando l'operatore apre davvero la riga.
	 *
	 * La PASSWORD non viene selezionata: gli Utente che tornano da qui ce l'hanno a
	 * null, ed e' voluto - questa lista finisce in risposta, non in un update.
	 *
	 * Due parametri scalari -> @Param obbligatorio.
	 */
	List<Utente> findPaginaUtenti(@Param("offset") Integer offset, @Param("limite") Integer limite);

	/**
	 * Quanti utenti in tutto, ignorando la pagina. Senza, il frontend non saprebbe
	 * quante pagine ci sono: la dimensione della lista ricevuta dice solo quanto e'
	 * grande la pagina.
	 */
	Integer contaUtenti();
}
