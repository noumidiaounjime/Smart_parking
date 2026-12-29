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

COMMIT;
