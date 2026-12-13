package projekat;

import projekat.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.SQLException;

public class Main {

    public static void main(String[] args) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            System.out.println("Uspesno povezivanje sa bazom!");
            System.out.println("Naziv baze: " + connection.getCatalog());

        } catch (SQLException e) {
            System.out.println("Greska pri povezivanju sa bazom!");
            e.printStackTrace();
        }
    }
}