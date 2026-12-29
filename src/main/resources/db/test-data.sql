BEGIN;

DELETE FROM stationnement
WHERE vehicule_id IN (
    SELECT id FROM vehicule WHERE immatriculation LIKE 'PDFTEST-%'
)
OR place_id IN (
    SELECT pl.id
    FROM place pl
    JOIN parking pa ON pa.id = pl.parking_id
    WHERE pa.nom LIKE 'PDFTEST-%'
);

DELETE FROM place
WHERE parking_id IN (
    SELECT id FROM parking WHERE nom LIKE 'PDFTEST-%'
);

DELETE FROM vehicule
WHERE immatriculation LIKE 'PDFTEST-%';

DELETE FROM parking
WHERE nom LIKE 'PDFTEST-%';

INSERT INTO parking (id, nom, adresse, capacite) VALUES
    (900001, 'PDFTEST-T01', 'Parking de test T01', 1),
    (900003, 'PDFTEST-T03', 'Parking de test T03', 2),
    (900004, 'PDFTEST-T04', 'Parking de test T04', 1),
    (900005, 'PDFTEST-T05', 'Parking de test T05', 1),
    (900006, 'PDFTEST-T06', 'Parking de test T06', 1),
    (900007, 'PDFTEST-T07', 'Parking de test T07', 1),
    (900008, 'PDFTEST-T08', 'Parking de test T08', 2),
    (900009, 'PDFTEST-T09', 'Parking de test T09', 4);

INSERT INTO place (id, numero, type, etat, parking_id) VALUES
    (910001, 1, 'STANDARD', 'LIBRE', 900001),
    (910003, 1, 'STANDARD', 'LIBRE', 900003),
    (910004, 2, 'STANDARD', 'LIBRE', 900003),
    (910005, 1, 'PMR', 'LIBRE', 900004),
    (910006, 1, 'STANDARD', 'OCCUPEE', 900005),
    (910007, 1, 'STANDARD', 'LIBRE', 900006),
    (910008, 1, 'STANDARD', 'HORS_SERVICE', 900007),
    (910009, 1, 'STANDARD', 'LIBRE', 900008),
    (910010, 2, 'ELECTRIQUE', 'LIBRE', 900008),
    (910011, 1, 'STANDARD', 'OCCUPEE', 900009),
    (910012, 2, 'STANDARD', 'LIBRE', 900009),
    (910013, 3, 'PMR', 'HORS_SERVICE', 900009),
    (910014, 4, 'ELECTRIQUE', 'LIBRE', 900009);

INSERT INTO vehicule (id, immatriculation, proprietaire, type, autorisation_pmr) VALUES
    (920001, 'PDFTEST-T01', 'Véhicule de test T01', 'NON_ELECTRIQUE', FALSE),
    (920003, 'PDFTEST-T03', 'Véhicule de test T03', 'NON_ELECTRIQUE', FALSE),
    (920004, 'PDFTEST-T04', 'Véhicule de test T04', 'NON_ELECTRIQUE', FALSE),
    (920005, 'PDFTEST-T05', 'Véhicule de test T05', 'NON_ELECTRIQUE', FALSE),
    (920006, 'PDFTEST-T06', 'Véhicule de test T06', 'NON_ELECTRIQUE', FALSE),
    (920007, 'PDFTEST-T07', 'Véhicule de test T07', 'NON_ELECTRIQUE', FALSE),
    (920008, 'PDFTEST-T08', 'Véhicule de test T08', 'ELECTRIQUE', FALSE),
    (920009, 'PDFTEST-T09-A', 'Véhicule de test T09 A', 'NON_ELECTRIQUE', FALSE),
    (920010, 'PDFTEST-T09-B', 'Véhicule de test T09 B', 'ELECTRIQUE', FALSE),
    (920011, 'PDFTEST-T09-ACTIF', 'Véhicule actif de test T09', 'NON_ELECTRIQUE', FALSE);

INSERT INTO stationnement
    (id, vehicule_id, place_id, date_entree, date_sortie, montant, statut)
VALUES
    (930005, 920005, 910006,
        (CURRENT_TIMESTAMP AT TIME ZONE 'Africa/Casablanca') - INTERVAL '2 hours 15 minutes',
        NULL, NULL, 'ACTIF'),
    (930009, 920009, 910011,
        TIMESTAMP '2026-01-01 08:00:00', TIMESTAMP '2026-01-01 10:15:00',
        15.00, 'CLOTURE'),
    (930010, 920010, 910011,
        TIMESTAMP '2026-01-01 09:15:00', TIMESTAMP '2026-01-01 10:15:00',
        10.00, 'CLOTURE'),
    (930011, 920011, 910011,
        TIMESTAMP '2026-01-01 10:00:00', NULL, NULL, 'ACTIF');

SELECT setval(pg_get_serial_sequence('parking', 'id'),
              (SELECT COALESCE(MAX(id), 1) FROM parking), TRUE);
SELECT setval(pg_get_serial_sequence('place', 'id'),
              (SELECT COALESCE(MAX(id), 1) FROM place), TRUE);
SELECT setval(pg_get_serial_sequence('vehicule', 'id'),
              (SELECT COALESCE(MAX(id), 1) FROM vehicule), TRUE);
SELECT setval(pg_get_serial_sequence('stationnement', 'id'),
              (SELECT COALESCE(MAX(id), 1) FROM stationnement), TRUE);

COMMIT;
