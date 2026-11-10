package mining.contest;

import java.net.URI;
import jacamo.rest.JCMRest;
import jacamo.rest.config.RestAppConfig;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

/** A versão 0.7 não reconhece --host-address; este adaptador fixa a interface local. */
public class LocalRest extends JCMRest {
    @Override public HttpServer startRestServer(int port,int attempts) {
        restServerURI=URI.create("http://127.0.0.1:"+port+"/");
        return GrizzlyHttpServerFactory.createHttpServer(restServerURI,new RestAppConfig());
    }
    @Override public void stop() {
        // JaCaMo encerra a própria thread do agente antes de fechar a plataforma.
        boolean interrupted=Thread.interrupted();
        try { super.stop(); }
        finally { if(interrupted) Thread.currentThread().interrupt(); }
    }
}
