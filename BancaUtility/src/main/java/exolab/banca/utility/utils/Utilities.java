package exolab.banca.utility.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import javax.mail.Message;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import exolab.banca.utility.errors.BusinessException;

/**
 * Utility trasversali condivise da tutti i moduli: generazione OTP e invio
 * mail. Metodi STATICI, classe non istanziabile (costruttore privato). Vive in
 * BancaUtility accanto a {@link CalcoloSaldo} e {@link PaginazioneValidation}.
 *
 * NB: non e' piu' "solo helper puri" - {@link #inviaMail} fa I/O SMTP (spostato
 * qui da MailService per renderlo chiamabile staticamente, senza iniezione
 * EJB).
 */
public final class Utilities {

	private static final Logger log = LogManager.getLogger(Utilities.class);
	private static final String MITTENTE = "no-reply@banca.local";
	// nome del file di configurazione SMTP sul classpath (radice del jar
	// BancaUtility)
	private static final String FILE_SMTP = "/smtp.properties";
	// caricate UNA volta all'avvio: la config non cambia a runtime
	private static final Properties PROPRIETA_SMTP = caricaProprietaSmtp();

	private Utilities() {
		// classe di soli metodi statici: nessuna istanza
	}

	public static String generaCodiceOtp() {
		int numero = (int) (System.currentTimeMillis() % 1_000_000);
		return String.format("%06d", numero);
	}

	/**
	 * Invia una mail di testo semplice via SMTP (Mailpit in test). L'I/O puo'
	 * fallire (Mailpit spento, rete): qui il try/catch SERVE - incarta il guasto
	 * TECNICO in {@link BusinessException} (500).
	 */
	public static void inviaMail(String destinatario, String oggetto, String corpo) throws BusinessException {
		log.debug("inizio invio mail a {}, oggetto='{}'", destinatario, oggetto);
		try {
			Session sessione = Session.getInstance(PROPRIETA_SMTP);
			Message messaggio = new MimeMessage(sessione);
			messaggio.setFrom(new InternetAddress(MITTENTE));
			// InternetAddress.parse rende la stringa un oggetto InternetAddress
			messaggio.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
			messaggio.setSubject(oggetto);
			messaggio.setText(corpo);
			Transport.send(messaggio);
			log.debug("mail consegnata a Mailpit per {}", destinatario);
		} catch (Exception eccezione) {
			log.error("errore tecnico nell'invio della mail a {}", destinatario, eccezione);
			throw new BusinessException("Errore durante l'invio della mail", eccezione);
		}
	}

	/**
	 * Carica le Properties SMTP dal file sul classpath ({@value #FILE_SMTP}, nella
	 * radice del jar BancaUtility). Le chiavi sono gia' quelle di JavaMail, quindi
	 * il file si passa cosi' com'e' a {@link Session#getInstance}. Su host/porta
	 * l'AMBIENTE ha priorita' sul file (MAIL_HOST/MAIL_PORT), per l'override in
	 * Docker senza ricompilare. Config assente/illeggibile = errore di avvio
	 * (fail-fast): senza SMTP l'invio mail non ha senso.
	 */
	private static Properties caricaProprietaSmtp() {
		Properties config = leggiFileSmtp();
		Properties props = new Properties();
		// stessa forma di prima (una put per chiave), ma i valori NON sono piu'
		// hardcodati:
		// arrivano dal file. Su host/porta l'env, se presente, vince sul default del
		// file.
		props.put("mail.smtp.host", System.getenv().getOrDefault("MAIL_HOST", config.getProperty("mail.smtp.host")));
		props.put("mail.smtp.port", System.getenv().getOrDefault("MAIL_PORT", config.getProperty("mail.smtp.port")));
		props.put("mail.transport.protocol", config.getProperty("mail.transport.protocol"));
		props.put("mail.smtp.auth", config.getProperty("mail.smtp.auth"));
		props.put("mail.smtp.starttls.enable", config.getProperty("mail.smtp.starttls.enable"));
		// TIMEOUT SMTP (ms): limitano QUANTO inviaMail puo' bloccare la transazione, e
		// quindi per quanto un pagamento tiene il READ lock. Senza, un SMTP/Mailpit che non
		// risponde appenderebbe il pagamento e, a cascata, lo scheduler che aspetta il drain.
		// connectiontimeout = attesa sulla connessione; timeout = attesa sulla lettura.
		// Default 5s se non presenti nel file.
		props.put("mail.smtp.connectiontimeout", config.getProperty("mail.smtp.connectiontimeout", "5000"));
		props.put("mail.smtp.timeout", config.getProperty("mail.smtp.timeout", "5000"));
		return props;
	}

	/**
	 * Legge il file {@value #FILE_SMTP} dal classpath in un Properties. Config
	 * assente/illeggibile = errore di avvio (fail-fast): senza SMTP l'invio mail
	 * non ha senso.
	 */
	private static Properties leggiFileSmtp() {
		Properties config = new Properties();
		// trova e legge il file smtp.properties, e ne estrae il contenuto asStream
		try (InputStream flussoConfig = Utilities.class.getResourceAsStream(FILE_SMTP)) {
			if (null == flussoConfig) {
				throw new IllegalStateException(FILE_SMTP + " non trovato nel classpath");
			}
			// legge il testo del file dallo stream e riempie l'oggetto config con le coppie
			// chiave=valore. ex mail.smtp.host=localhost
			// mail.smtp.port=1025
			config.load(flussoConfig);
		} catch (IOException eccezione) {
			throw new IllegalStateException("Impossibile leggere " + FILE_SMTP, eccezione);
		}
		return config;
	}
}
