INSERT INTO fleet_guard (id, version)
VALUES (1, 0);

INSERT INTO users (username, first_name, last_name)
VALUES ('user357_01', 'Luka', 'Ristovic'),
       ('user357_02', 'Marko', 'Markovic'),
       ('user357_03', 'Petar', 'Petrovic');

INSERT INTO vehicles (
    registration_number,
    brand,
    model,
    category,
    status,
    kilometers,
    last_service_km
)
VALUES
    ('KG-357-AA', 'Toyota', 'Yaris',
     'CAR', 'AVAILABLE', 85000, 80000),

    ('KG-357-AB', 'Skoda', 'Octavia',
     'CAR', 'AVAILABLE', 111900, 100000),

    ('KG-357-AC', 'Volkswagen', 'Transporter',
     'VAN', 'AVAILABLE', 150000, 145000),

    ('KG-357-AD', 'MAN', 'TGL',
     'TRUCK', 'AVAILABLE', 220000, 215000),

    ('KG-357-AE', 'Renault', 'Clio',
     'CAR', 'IN_SERVICE', 132500, 120000);

INSERT INTO services (
    vehicle_id,
    service_date,
    kilometers,
    status
)
VALUES (5, CURRENT_DATE, 132500, 'PENDING');