package exolab.banca.rest.cors;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.Provider;

/**
 * Filtro CORS lato backend.
 *
 * Perche' questa classe e non {@code @WebFilter} o {@code web.xml}?
 * - Il progetto attiva JAX-RS senza web.xml (vedi RestApplication con @ApplicationPath).
 * - Annotando la classe con {@link Provider}, RESTEasy la SCOPRE da sola, esattamente
 *   come fa con le classi @Path. Quindi: nessuna registrazione manuale, nessun web.xml,
 *   nessuna annotazione @WebFilter.

 */
@Provider
public class CorsFilter implements ContainerRequestFilter, ContainerResponseFilter {
	private static final Logger log = LogManager.getLogger(CorsFilter.class);

    /**
     * Origine del frontend autorizzata a chiamare queste API.
     * E' il dev server di Vite/React (porta 5173 di default).
     * Nota: si mette l'origine ESPLICITA (non "*") perche' e' piu' sicuro e perche'
     * "*" non e' compatibile con eventuali credenziali (cookie). Qui credenziali non
     * ce ne sono, ma teniamo comunque l'origine esplicita come buona pratica.
     */
    private static final String ORIGINE_CONSENTITA = "http://localhost:5173";

    /**
     * FASE 1 - sulla richiesta in entrata.
     * Se il metodo HTTP e' OPTIONS, e' il preflight del browser: lo "corto-circuitiamo"
     * rispondendo subito 200, senza lasciare proseguire la richiesta verso l'endpoint.
     * Gli header CORS veri e propri verranno comunque aggiunti dalla FASE 2 (la response
     * filter gira anche su questa risposta che stiamo impostando qui con abortWith).
     */
    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        // Stampa diagnostica: vediamo OGNI richiesta che entra, con metodo e path.
        // Durante un login cross-origin qui vedremo PRIMA "OPTIONS .../utenti/login"
        // (il preflight del browser) e POI "POST .../utenti/login" (la chiamata vera).
        log.debug("[CorsFilter] richiesta in entrata: {} {} | Origin: {}",
                requestContext.getMethod(), requestContext.getUriInfo().getPath(),
                requestContext.getHeaderString("Origin"));

        if ("OPTIONS".equalsIgnoreCase(requestContext.getMethod())) {
            log.debug("[CorsFilter] e' un PREFLIGHT: rispondo 200 senza chiamare l'endpoint");
            requestContext.abortWith(Response.ok().build());
        }
    }

    /**
     * FASE 2 - sulla risposta in uscita (vale per OPTIONS e per tutte le altre).
     * Aggiunge gli header CORS che dicono al browser:
     *  - chi puo' chiamarmi (Allow-Origin)
     *  - quali metodi sono permessi (Allow-Methods)
     *  - quali header il client puo' inviare (Allow-Headers)
     *  - per quanti secondi il browser puo' mettere in cache il preflight (Max-Age),
     *    cosi' non rifa' la OPTIONS ad ogni chiamata.
     */
    @Override
    public void filter(ContainerRequestContext requestContext,
                       ContainerResponseContext responseContext) throws IOException {
        responseContext.getHeaders().add("Access-Control-Allow-Origin", ORIGINE_CONSENTITA);
        responseContext.getHeaders().add("Access-Control-Allow-Methods", "GET, POST");
        responseContext.getHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Utente-Id");
        responseContext.getHeaders().add("Access-Control-Max-Age", "3600");

        // Stampa diagnostica: confermiamo che gli header CORS sono stati aggiunti alla
        // risposta in uscita. Se questa riga compare nel log ma il browser blocca lo
        // stesso, il problema e' altrove (es. origine sbagliata), non nel filtro.
        log.debug("[CorsFilter] risposta in uscita: {} {} -> header CORS aggiunti (Allow-Origin: {})",
                requestContext.getMethod(), requestContext.getUriInfo().getPath(), ORIGINE_CONSENTITA);
    }
}
