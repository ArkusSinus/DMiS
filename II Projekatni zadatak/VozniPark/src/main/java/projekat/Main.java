package projekat;

import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;

import projekat.config.RestConfig;
import projekat.config.SwaggerHttpHandler;
import projekat.config.ReservationConfig;

import java.net.URI;
import java.util.concurrent.CountDownLatch;

public class Main {

    public static final String BASE_URL = "http://localhost:8080/api/";

    public static void main(String[] args) throws Exception {

        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(
                URI.create(BASE_URL),
                new RestConfig(),
                false
        );

        server.getServerConfiguration().addHttpHandler(
                new SwaggerHttpHandler(),
                "/swagger",
                "/swagger/*"
        );

        server.start();

        Runtime.getRuntime().addShutdownHook(
                new Thread(server::shutdownNow)
        );

        System.out.println("REST server je pokrenut.");
        System.out.println("API: " + BASE_URL);
        System.out.println("Swagger: http://localhost:8080/swagger/");
        System.out.println("Rezim zakljucavanja: " + ReservationConfig.LOCKING_MODE);

        new CountDownLatch(1).await();
    }
}