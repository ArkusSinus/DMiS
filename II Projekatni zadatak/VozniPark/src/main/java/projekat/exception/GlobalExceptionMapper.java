package projekat.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import projekat.dto.ErrorResponse;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Exception> {

    @Override
    public Response toResponse(Exception exception) {

        int status;
        String title;
        String detail;

        if (exception instanceof BadRequestException) {

            status = 400;
            title = "Bad Request";
            detail = exception.getMessage();

        } else if (exception instanceof NotFoundException) {

            status = 404;
            title = "Not Found";
            detail = exception.getMessage();

        } else if (exception instanceof ConflictException) {

            status = 409;
            title = "Conflict";
            detail = exception.getMessage();

        } else if (exception instanceof WebApplicationException webException) {

            status = webException.getResponse().getStatus();
            title = webException.getResponse()
                    .getStatusInfo().getReasonPhrase();
            detail = "HTTP zahtev nije uspesno obradjen.";

        } else {

            status = 500;
            title = "Internal Server Error";
            detail = "Doslo je do interne greske.";

            exception.printStackTrace();
        }

        ErrorResponse error = new ErrorResponse(
                "about:blank",
                title,
                status,
                detail
        );

        return Response.status(status)
                .type("application/problem+json")
                .entity(error)
                .build();
    }
}