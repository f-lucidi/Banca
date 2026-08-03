package exolab.banca.controller.interfaces;

import java.util.List;

import javax.ejb.Local;

import org.apache.ibatis.session.SqlSession;

import exolab.banca.model.Conto;
import exolab.banca.model.Movimento;
import exolab.banca.utility.dto.ContoRequestDTO;
import exolab.banca.utility.dto.ContoResponseDTO;
import exolab.banca.utility.errors.BusinessException;

/**
 * Vista locale EJB di {@link exolab.banca.controller.ContoController}: espone l'intera superficie pubblica
 * del tentacolo, AUTONOMI e INTERNI insieme (vedi il javadoc dell'implementazione per
 * la differenza).
 *
 * La iniettano sia {@code ContoApiImpl} (solo gli AUTONOMI: getAllConti, creaConto,
 * aggiornaConto, disattivaConto) sia {@link exolab.banca.controller.CommonController} (solo gli INTERNI:
 * caricaPerId, caricaPerIban, applicaMovimentoAlSaldo, stornaMovimentoDalSaldo,
 * aggiornaStatoPerUtente), ciascuno usando solo la meta' che gli serve.
 */
@Local
public interface IContoController {

	List<ContoResponseDTO> getAllConti(String emailChiamante) throws BusinessException;

	List<ContoResponseDTO> getContiByUtente(Integer idUtente, String emailChiamante) throws BusinessException;

	ContoResponseDTO creaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException;

	ContoResponseDTO aggiornaConto(ContoRequestDTO richiestaContoDTO) throws BusinessException;

	void disattivaConto(Integer id, String emailChiamante) throws BusinessException;

	List<ContoResponseDTO> findAll(SqlSession sessione) throws BusinessException;

	Conto caricaPerId(SqlSession sessione, Integer id) throws BusinessException;

	Conto caricaPerIban(SqlSession sessione, String iban) throws BusinessException;

	// insert/update/disattiva NON sono qui: sono stati inlinati nelle rispettive teste
	// (creaConto/aggiornaConto/disattivaConto), che erano i loro unici chiamati.

	void aggiornaStatoPerUtente(SqlSession sessione, Integer idUtente, Integer idStato) throws BusinessException;

	void applicaMovimentoAlSaldo(SqlSession sessione, Movimento movimento) throws BusinessException;

	void stornaMovimentoDalSaldo(SqlSession sessione, Movimento movimento) throws BusinessException;
}
