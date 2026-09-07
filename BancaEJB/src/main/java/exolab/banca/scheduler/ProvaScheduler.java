package exolab.banca.scheduler;

import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.Startup;
import javax.naming.InitialContext;

import exolab.banca.scheduler.controller.ProvaController;
import exolab.banca.scheduler.service.ProvaService;

// Scheduler di PROVA: UNICO EJB della catena (@Singleton avviato allo @Startup).
// NON inietta: prende il service (che e' un EJB) con un lookup JNDI COL PATH, poi
// crea il controller con new e gli passa il service gia' gestito come parametro.
@Singleton
@Startup
public class ProvaScheduler {

	private static final String JNDI_PROVA_SERVICE = "java:module/ProvaService!exolab.banca.scheduler.service.ProvaService";

	@Schedule(second = "*/10", minute = "*", hour = "*", persistent = false)
	public void eseguiProva() {
		System.out.println("(ENTRY-POINT) Scheduler partito");
		try {
			ProvaService provaService = (ProvaService) new InitialContext().lookup(JNDI_PROVA_SERVICE);
			new ProvaController().gestisciProva(provaService);
		} catch (Exception eccezione) {
			System.out.println("(ENTRY-POINT) lookup/chiamata fallita: " + eccezione.getMessage());
		}
	}
}
