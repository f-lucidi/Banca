package exolab.banca.rest;

import javax.ws.rs.ApplicationPath;
import javax.ws.rs.core.Application;

import exolab.banca.utility.constants.ApiPaths;

/**
 * Attiva JAX-RS senza web.xml.
 * Tutti gli endpoint REST saranno sotto il path /api (es. /api/ruoli).
 */
@ApplicationPath(ApiPaths.API)
public class RestApplication extends Application {
	// Vuota: RESTEasy scopre automaticamente le classi @Path
}
