package projekat.voznipark2.loadtest;

import java.io.InputStream;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class ReservationLoadTest {

    private static final String API_URL =
            "http://localhost:8080/api/reservations";

    private static final int REQUEST_COUNT = 50;

    private static final LocalDate START_DATE =
            LocalDate.now().plusDays(30);

    private static final LocalDate END_DATE =
            START_DATE.plusDays(3);

    private static final Properties properties = new Properties();

    private static final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public static void main(String[] args) throws Exception {

        loadProperties();

        String mode = properties.getProperty("reservation.locking");

        if (mode == null || !List.of(
                "PESSIMISTIC",
                "OPTIMISTIC"
        ).contains(mode)) {
            throw new IllegalArgumentException(
                    "Nepoznat rezim zakljucavanja."
            );
        }

        List<Long> userIds = getTestUserIds();

        long vehicleId = getTestVehicleId();

        if (userIds.size() != REQUEST_COUNT) {
            throw new IllegalStateException(
                    "Potrebno je tacno 50 test korisnika. Pronadjeno: "
                            + userIds.size()
            );
        }

        if (countReservations(vehicleId) != 0) {
            throw new IllegalStateException(
                    "Test termin nije slobodan. Ocisti prethodne test rezervacije."
            );
        }

        ExecutorService executor =
                Executors.newFixedThreadPool(REQUEST_COUNT);

        CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<String>> futures = new ArrayList<>();

        Files.createDirectories(Path.of("logs"));

        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        );

        Path logFile = Path.of(
                "logs",
                "rezervacije_357_B_" + mode + "_" + timestamp + ".log"
        );

        int successful = 0;
        int rejected = 0;
        int errors = 0;

        try (PrintWriter log = new PrintWriter(
                Files.newBufferedWriter(logFile))) {

            print(log, "=== TEST KONKURENTNOSTI 357 - DEO B ===");

            print(log, "Tehnologija: Spring Boot + JPA");
            print(log, "Datum testa: " + LocalDateTime.now());
            print(log, "Rezim: " + mode);
            print(log, "Izolacija: READ_COMMITTED");
            print(log, "Vozilo ID: " + vehicleId);
            print(log, "Registracija: KG-357-AA");
            print(log, "Termin: " + START_DATE + " - " + END_DATE);
            print(log, "Broj zahteva: " + REQUEST_COUNT);

            print(log, "Rezervacije pre testa: "
                    + countReservations(vehicleId));

            print(log, "\n=== POJEDINACNI ZAHTEVI ===");

            for (Long userId : userIds) {

                futures.add(executor.submit(() -> {

                    String json = """
                            {
                                "userId": %d,
                                "vehicleId": %d,
                                "startDate": "%s",
                                "endDate": "%s"
                            }
                            """.formatted(
                            userId,
                            vehicleId,
                            START_DATE,
                            END_DATE
                    );

                    HttpRequest request = HttpRequest.newBuilder()
                            .uri(URI.create(API_URL))
                            .timeout(Duration.ofSeconds(60))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(json))
                            .build();

                    ready.countDown();

                    start.await();

                    try {

                        HttpResponse<String> response = client.send(
                                request,
                                HttpResponse.BodyHandlers.ofString()
                        );

                        return response.statusCode()
                                + " | userId=" + userId
                                + " | " + response.body();

                    } catch (Exception e) {

                        return "ERROR | userId=" + userId
                                + " | " + e.getMessage();
                    }
                }));
            }

            if (!ready.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Sve niti nisu spremne za pokretanje testa."
                );
            }

            long startTime = System.nanoTime();

            start.countDown();

            for (Future<String> future : futures) {

                String result = future.get();

                print(log, result);

                if (result.startsWith("201 |")) {
                    successful++;
                } else if (result.startsWith("409 |")) {
                    rejected++;
                } else {
                    errors++;
                }
            }

            long duration =
                    (System.nanoTime() - startTime) / 1_000_000;

            int databaseCount = countReservations(vehicleId);

            print(log, "\n=== REZULTATI TESTA ===");

            print(log, "Uspesni zahtevi: " + successful);
            print(log, "Odbijeni zahtevi: " + rejected);
            print(log, "Ostale greske: " + errors);
            print(log, "Rezervacije u bazi: " + databaseCount);
            print(log, "Trajanje testa: " + duration + " ms");

            print(log, "Dvostruka rezervacija: "
                    + (databaseCount > 1 ? "DA" : "NE"));

            boolean passed =
                    successful == 1
                            && rejected == REQUEST_COUNT - 1
                            && errors == 0
                            && databaseCount == 1;

            print(log, "Rezultat testa: "
                    + (passed ? "USPESAN" : "NEUSPESAN"));

            if (log.checkError()) {
                throw new IllegalStateException(
                        "Greska prilikom upisa log fajla."
                );
            }

        } finally {

            start.countDown();
            executor.shutdownNow();
        }

        System.out.println(
                "\nLog sacuvan: " + logFile.toAbsolutePath()
        );
    }

    private static void loadProperties() throws Exception {

        try (InputStream input = ReservationLoadTest.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "application.properties nije pronadjen."
                );
            }

            properties.load(input);
        }
    }

    private static Connection getConnection() throws SQLException {

        return DriverManager.getConnection(
                properties.getProperty("spring.datasource.url"),
                properties.getProperty("spring.datasource.username"),
                properties.getProperty("spring.datasource.password")
        );
    }

    private static List<Long> getTestUserIds() throws SQLException {

        List<Long> ids = new ArrayList<>();

        String sql = """
                SELECT id
                FROM users
                WHERE username LIKE 'load357!_%' ESCAPE '!'
                ORDER BY username
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                ids.add(resultSet.getLong("id"));
            }
        }

        return ids;
    }

    private static long getTestVehicleId() throws SQLException {

        String sql = """
                SELECT id
                FROM vehicles
                WHERE registration_number = 'KG-357-AA'
                  AND status = 'AVAILABLE'
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getLong("id");
            }
        }

        throw new SQLException(
                "Test vozilo KG-357-AA nije dostupno."
        );
    }

    private static int countReservations(long vehicleId)
            throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM reservations
                WHERE vehicle_id = ?
                  AND status = 'ACTIVE'
                  AND start_date < ?
                  AND end_date > ?
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setLong(1, vehicleId);
            statement.setObject(2, END_DATE);
            statement.setObject(3, START_DATE);

            try (ResultSet resultSet = statement.executeQuery()) {

                resultSet.next();

                return resultSet.getInt(1);
            }
        }
    }

    private static void print(PrintWriter log, String message) {

        System.out.println(message);
        log.println(message);
        log.flush();
    }
}