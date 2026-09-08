package exolab.banca.scheduler;

import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.Startup;
import javax.inject.Inject;

import exolab.banca.controller.interfaces.ICommonController;

// Scheduler: EJB @Singleton avviato allo @Startup. Il lock lo prende (BLOCCANTE, JVM +
// DB) il batch stesso in annullaPagamentiCartaScaduti, sulla sua sessione: serve la
// CERTEZZA che venga eseguito, quindi aspetta senza timeout e non salta mai il giro.
// Lo scheduler quindi si limita a invocarlo. Vedi exolab.banca.concurrency.LockManager.
@Singleton
@Startup
public class ProvaScheduler {

	@Inject
	private ICommonController commonController;

	@Schedule(second = "0", minute = "*/5", hour = "*", persistent = false)
	public void eseguiProva() {
		System.out.println("(ENTRY-POINT) Scheduler partito");
		try {
			int annullati = commonController.annullaPagamentiCartaScaduti();
			System.out.println("(ENTRY-POINT) batch scaduti-OTP: annullati " + annullati);
		} catch (Exception eccezione) {
			System.out.println("(ENTRY-POINT) batch fallito: " + eccezione.getMessage());
		}
	}
}
