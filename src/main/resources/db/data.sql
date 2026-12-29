INSERT INTO parking (id, nom, adresse, capacite) VALUES
    (1, 'Parking Centre', 'Avenue Mohammed V', 10),
    (2, 'Parking Gare', 'Place de la Gare', 10);

INSERT INTO place (id, numero, type, etat, parking_id) VALUES
    (1, 1, 'STANDARD', 'OCCUPEE', 1),
    (2, 2, 'STANDARD', 'LIBRE', 1),
    (3, 3, 'STANDARD', 'LIBRE', 1),
    (4, 4, 'STANDARD', 'LIBRE', 1),
    (5, 5, 'STANDARD', 'LIBRE', 1),
    (6, 6, 'STANDARD', 'LIBRE', 1),
    (7, 7, 'ELECTRIQUE', 'LIBRE', 1),
    (8, 8, 'ELECTRIQUE', 'LIBRE', 1),
    (9, 9, 'PMR', 'LIBRE', 1),
    (10, 10, 'PMR', 'HORS_SERVICE', 1),
    (11, 1, 'STANDARD', 'LIBRE', 2),
    (12, 2, 'STANDARD', 'LIBRE', 2),
    (13, 3, 'STANDARD', 'LIBRE', 2),
    (14, 4, 'STANDARD', 'LIBRE', 2),
    (15, 5, 'STANDARD', 'LIBRE', 2),
    (16, 6, 'STANDARD', 'LIBRE', 2),
    (17, 7, 'ELECTRIQUE', 'LIBRE', 2),
    (18, 8, 'ELECTRIQUE', 'LIBRE', 2),
    (19, 9, 'PMR', 'LIBRE', 2),
    (20, 10, 'PMR', 'HORS_SERVICE', 2);

INSERT INTO vehicule (id, immatriculation, proprietaire, type, autorisation_pmr) VALUES
    (1, 'AA-101-AA', 'Amina El Mansouri', 'NON_ELECTRIQUE', FALSE),
    (2, 'BB-202-BB', 'Youssef Amrani', 'ELECTRIQUE', FALSE),
    (3, 'CC-303-CC', 'Salma Idrissi', 'ELECTRIQUE', TRUE),
    (4, 'DD-404-DD', 'Omar Alaoui', 'NON_ELECTRIQUE', FALSE),
    (5, 'EE-505-EE', 'Nadia Berrada', 'ELECTRIQUE', FALSE),
    (6, 'FF-606-FF', 'Karim Benali', 'NON_ELECTRIQUE', TRUE),
    (7, 'GG-707-GG', 'Lina Tazi', 'NON_ELECTRIQUE', FALSE),
    (8, 'HH-808-HH', 'Mehdi Chraibi', 'ELECTRIQUE', FALSE);

INSERT INTO stationnement (vehicule_id, place_id, date_entree, date_sortie, montant, statut) VALUES
    (1, 1, (CURRENT_TIMESTAMP AT TIME ZONE 'Africa/Casablanca') - INTERVAL '30 minutes',
        NULL, NULL, 'ACTIF'),
    (2, 2, (CURRENT_TIMESTAMP AT TIME ZONE 'Africa/Casablanca') - INTERVAL '4 hours 30 minutes',
        (CURRENT_TIMESTAMP AT TIME ZONE 'Africa/Casablanca') - INTERVAL '2 hours 15 minutes',
        15.00, 'CLOTURE');

SELECT setval(pg_get_serial_sequence('parking', 'id'), (SELECT MAX(id) FROM parking));
SELECT setval(pg_get_serial_sequence('place', 'id'), (SELECT MAX(id) FROM place));
SELECT setval(pg_get_serial_sequence('vehicule', 'id'), (SELECT MAX(id) FROM vehicule));
