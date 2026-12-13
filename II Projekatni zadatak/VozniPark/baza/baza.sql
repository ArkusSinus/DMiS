CREATE
DATABASE IF NOT EXISTS fleet_management_357
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE voznipark_357;

CREATE TABLE users
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    username   VARCHAR(80) NOT NULL UNIQUE,
    first_name VARCHAR(80) NOT NULL,
    last_name  VARCHAR(80) NOT NULL,
    version    BIGINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB;

CREATE TABLE vehicles
(
    id                   BIGINT      NOT NULL AUTO_INCREMENT,
    registration_number  VARCHAR(30) NOT NULL UNIQUE,
    brand                VARCHAR(80) NOT NULL,
    model                VARCHAR(80) NOT NULL,
    category             VARCHAR(30) NOT NULL,
    status               VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE',
    mileage              INT         NOT NULL DEFAULT 0,
    last_service_mileage INT         NOT NULL DEFAULT 0,
    version              BIGINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT chk_vehicle_category CHECK (category IN ('CAR', 'VAN', 'TRUCK')),
    CONSTRAINT chk_vehicle_status CHECK (status IN ('AVAILABLE', 'IN_USE', 'IN_SERVICE', 'RETIRED')),
    CONSTRAINT chk_vehicle_mileage CHECK (last_service_mileage >= 0 AND mileage >= last_service_mileage),
    INDEX                idx_vehicle_filter (status, category)
) ENGINE=InnoDB;

CREATE TABLE reservations
(
    id               BIGINT      NOT NULL AUTO_INCREMENT,
    user_id          BIGINT      NOT NULL,
    vehicle_id       BIGINT      NOT NULL,
    start_date       DATE        NOT NULL,
    end_date         DATE        NOT NULL,
    status           VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    returned_mileage INT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reservation_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT chk_reservation_dates CHECK (end_date > start_date),
    CONSTRAINT chk_reservation_status CHECK (status IN ('ACTIVE', 'CANCELLED', 'COMPLETED')),
    CONSTRAINT chk_returned_mileage CHECK (returned_mileage IS NULL OR returned_mileage >= 0),
    INDEX            idx_reservation_overlap (vehicle_id, status, start_date, end_date),
    INDEX            idx_reservation_user (user_id, status)
) ENGINE=InnoDB;

CREATE TABLE services
(
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    vehicle_id     BIGINT      NOT NULL,
    service_date   DATE        NOT NULL,
    mileage        INT         NOT NULL,
    status         VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    completed_date DATE NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_service_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id),
    CONSTRAINT chk_service_mileage CHECK (mileage >= 0),
    CONSTRAINT chk_service_status CHECK (status IN ('PENDING', 'COMPLETED')),
    CONSTRAINT chk_service_dates CHECK (completed_date IS NULL OR completed_date >= service_date),
    INDEX          idx_service_vehicle (vehicle_id, status)
) ENGINE=InnoDB;


CREATE TABLE fleet_guard
(
    id      INT    NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB;
INSERT INTO fleet_guard (id)
VALUES (1);

INSERT INTO users (username, first_name, last_name)
VALUES ('user357_01', 'Marko', 'Markovic'),
       ('user357_02', 'Ana', 'Anic'),
       ('user357_03', 'Petar', 'Petrovic');


INSERT INTO users (username, first_name, last_name)
SELECT CONCAT('load357_', LPAD(n, 2, '0')), CONCAT('Test357_', n), 'Load357'
FROM (SELECT a.n + 10 * b.n + 1 AS n
      FROM (SELECT 0 n
            UNION ALL
            SELECT 1
            UNION ALL
            SELECT 2
            UNION ALL
            SELECT 3
            UNION ALL
            SELECT 4
            UNION ALL
            SELECT 5
            UNION ALL
            SELECT 6
            UNION ALL
            SELECT 7
            UNION ALL
            SELECT 8
            UNION ALL
            SELECT 9) a
               CROSS JOIN (SELECT 0 n
                           UNION ALL
                           SELECT 1
                           UNION ALL
                           SELECT 2
                           UNION ALL
                           SELECT 3
                           UNION ALL
                           SELECT 4) b) nums
ORDER BY n;

INSERT INTO vehicles (registration_number, brand, model, category, status, mileage, last_service_mileage)
VALUES ('KG-357-AA', 'Toyota', 'Yaris', 'CAR', 'AVAILABLE', 85000, 80000),
       ('KG-357-AB', 'Skoda', 'Octavia', 'CAR', 'AVAILABLE', 111900, 100000),
       ('KG-357-AC', 'Volkswagen', 'Transporter', 'VAN', 'AVAILABLE', 150000, 145000),
       ('KG-357-AD', 'MAN', 'TGL', 'TRUCK', 'AVAILABLE', 220000, 215000),
       ('KG-357-AE', 'Renault', 'Clio', 'CAR', 'IN_SERVICE', 132500, 120000);


INSERT INTO reservations (user_id, vehicle_id, start_date, end_date, status)
SELECT u.id, v.id, CURRENT_DATE + INTERVAL 7 DAY, CURRENT_DATE + INTERVAL 10 DAY, 'ACTIVE'
FROM users u CROSS JOIN vehicles v
WHERE u.username = 'user357_01' AND v.registration_number = 'KG-357-AB';

INSERT INTO services (vehicle_id, service_date, mileage, status)
SELECT id, CURRENT_DATE, mileage, 'PENDING'
FROM vehicles
WHERE registration_number = 'KG-357-AE';


SHOW
TABLES;
SELECT *
FROM vehicles;
SELECT COUNT(*) AS user_count
FROM users;
SELECT *
FROM reservations;
SELECT *
FROM services;
