ALTER TABLE vessel_photos
    ADD COLUMN detected_imo CHAR(7),
    ADD CONSTRAINT ck_vessel_photos_detected_imo CHECK (detected_imo ~ '^[0-9]{7}$');
