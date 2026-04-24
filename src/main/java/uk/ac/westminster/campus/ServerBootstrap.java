package uk.ac.westminster.campus;

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import org.glassfish.jersey.servlet.ServletContainer;

/**
 * Entry point for the Westminster Campus REST API.
 * <p>
 * Boots an embedded Jetty 11 server and mounts the JAX-RS application
 * defined in {@link RestConfig} at {@code /api/v1/*}. The Jersey
 * {@link ServletContainer} is wrapped in a Jetty {@link ServletContextHandler}
 * so that we get a real servlet context and the {@code @ApplicationPath}
 * declared on {@link RestConfig} is honoured.
 */
public final class ServerBootstrap {

    private static final int    PORT          = 8080;
    private static final String CONTEXT_PATH  = "/";
    private static final String SERVLET_PATH  = "/api/v1/*";
    private static final String BASE_URL      = "http://localhost:" + PORT + "/api/v1/";

    private ServerBootstrap() {
        // utility holder, no instances
    }

    public static void main(String[] args) throws Exception {
        final Server jetty = new Server(PORT);

        final ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath(CONTEXT_PATH);

        // hand the JAX-RS application off to a Jersey servlet
        final ServletHolder jersey = new ServletHolder(new ServletContainer(new RestConfig()));
        jersey.setInitOrder(1);
        context.addServlet(jersey, SERVLET_PATH);

        jetty.setHandler(context);
        jetty.start();

        System.out.println("============================================");
        System.out.println(" Westminster Campus REST API is up");
        System.out.println(" Listening on: " + BASE_URL);
        System.out.println(" Press Ctrl+C to terminate.");
        System.out.println("============================================");

        jetty.join();
    }
}
