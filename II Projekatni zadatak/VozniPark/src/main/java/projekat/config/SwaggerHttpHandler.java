package projekat.config;

import org.glassfish.grizzly.http.server.HttpHandler;
import org.glassfish.grizzly.http.server.Request;
import org.glassfish.grizzly.http.server.Response;

import java.io.InputStream;

public class SwaggerHttpHandler extends HttpHandler {

    private static final String WEBJAR_PATH =
            "META-INF/resources/webjars/swagger-ui/5.20.0/";

    @Override
    public void service(Request request, Response response) throws Exception {

        String path = request.getRequestURI();

        if (path.equals("/swagger")) {
            response.sendRedirect("/swagger/");
            return;
        }

        String resource;
        String contentType;

        switch (path) {

            case "/swagger/", "/swagger/index.html" -> {
                resource = "swagger/index.html";
                contentType = "text/html";
            }

            case "/swagger/swagger-ui.css" -> {
                resource = WEBJAR_PATH + "swagger-ui.css";
                contentType = "text/css";
            }

            case "/swagger/swagger-ui-bundle.js" -> {
                resource = WEBJAR_PATH + "swagger-ui-bundle.js";
                contentType = "application/javascript";
            }

            default -> {
                response.setStatus(404);
                return;
            }
        }

        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream(resource)) {

            if (input == null) {
                response.setStatus(404);
                return;
            }

            response.setContentType(contentType + ";charset=UTF-8");

            input.transferTo(response.getOutputStream());
        }
    }
}