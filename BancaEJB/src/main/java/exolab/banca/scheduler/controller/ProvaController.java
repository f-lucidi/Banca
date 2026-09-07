package exolab.banca.scheduler.controller;

import exolab.banca.scheduler.service.ProvaService;
import exolab.banca.utility.errors.BusinessException;

// POJO: riceve il service (gia' gestito, ottenuto dallo scheduler via lookup JNDI)
// come PARAMETRO e lo usa. Non inietta e non crea il service.
public class ProvaController {

	public void gestisciProva(ProvaService provaService) {
		System.out.println("(CONTROLLER) Chiamo il service");
		try {
			provaService.stampaProva();
		} catch (BusinessException eccezione) {
			System.out.println("(CONTROLLER) errore dal service: " + eccezione.getMessage());
		}
	}
}
