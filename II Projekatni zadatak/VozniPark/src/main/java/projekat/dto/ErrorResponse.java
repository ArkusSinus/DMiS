package projekat.dto;

public record ErrorResponse(
        String type,
        String title,
        int status,
        String detail
) {
}