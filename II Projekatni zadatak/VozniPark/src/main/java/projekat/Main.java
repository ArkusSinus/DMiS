package projekat;

import projekat.service.VehicleService;
import projekat.exception.NotFoundException;

public class Main {

    public static void main(String[] args) {

        VehicleService vehicleService = new VehicleService();

        System.out.println("=== SVA VOZILA ===");

        vehicleService.findAll(null, null, 0, 10)
                .forEach(System.out::println);

        System.out.println("\n=== VOZILO SA ID 1 ===");

        System.out.println(vehicleService.findById(1L));

        System.out.println("\n=== TEST NEPOSTOJECEG VOZILA ===");

        try {
            vehicleService.findById(99999L);
        } catch (NotFoundException e) {
            System.out.println(e.getMessage());
        }
    }
}