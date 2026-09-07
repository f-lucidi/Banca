package exolab.banca.scheduler.service;

import javax.ejb.Stateless;
import javax.inject.Inject;

import exolab.banca.controller.interfaces.IUtenteController;
import exolab.banca.utility.errors.BusinessException;

// EJB @Stateless: essendo gestito, l'@Inject FUNZIONA (il service PUO' iniettare).
// Ed essendo un EJB e' pubblicato in JNDI, quindi lo scheduler puo' prenderlo via
// lookup col path (senza doverlo iniettare).
@Stateless
public class ProvaService {

	@Inject
	private IUtenteController utenteController;

	public void stampaProva() throws BusinessException {
		System.out.println("(SERVICE) Prova eseguita, chiamo UtenteController");
		utenteController.stampaTest();
	}
}
