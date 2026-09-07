package exolab.banca.rest.endpoints;

import java.net.HttpURLConnection;

import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.errors.BusinessException;
import exolab.banca.utility.utils.Utilities;

@Path("/test-mail")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TestMailApiImpl {

	private static final Logger log = LogManager.getLogger(TestMailApiImpl.class);

	@GET
	@Path("/invia")
	public Response testInviaMail(@QueryParam("to") String destinatario) {
		log.debug("inizio metodo testInviaMail in TestMailApiImpl");
		try {
			String target = (destinatario != null && !destinatario.isBlank()) ? destinatario : "test@banca.local";
			String otp = Utilities.generaCodiceOtp();

			Utilities.inviaMail(target, "Test Connessione SMTP Mailpit",
					"Se vedi questa mail, il server SMTP risponde correttamente! OTP generato: " + otp);

			return CostruttoreRisposta.build("MAIL INVIATA CON SUCCESSO A " + target + " (OTP: " + otp + ")",
					HttpURLConnection.HTTP_OK);

		} catch (BusinessException eccezione) {
			log.warn("invio mail fallito per guasto tecnico o SMTP non raggiungibile ({}): {}", eccezione.getTipo(),
					eccezione.getMessage());
			return CostruttoreRisposta.buildRisposta("ERRORE INVIO MAIL: SERVER SMTP NON RAGGIUNGIBILE",
					HttpURLConnection.HTTP_INTERNAL_ERROR);

		} catch (Exception eccezione) {
			log.error("errore inatteso in testInviaMail", eccezione);
			return CostruttoreRisposta.buildRisposta("ERRORE INATTESO DURANTE L'INVIO MAIL",
					HttpURLConnection.HTTP_INTERNAL_ERROR);
		}
	}
}