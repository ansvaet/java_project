ALTER TABLE vessel_photos
    ADD COLUMN predicted_type_code  VARCHAR(30),
    ADD COLUMN predicted_confidence NUMERIC(5, 4),
    ADD CONSTRAINT ck_vessel_photos_confidence CHECK (predicted_confidence BETWEEN 0 AND 1);
