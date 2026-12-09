ALTER TABLE machine
    ADD COLUMN machine_ref VARCHAR(100) NULL,
    ADD COLUMN description VARCHAR(255) NULL,
    ADD COLUMN workshop_id INT NULL,
    MODIFY COLUMN equipment_id INT NULL;

UPDATE machine m
JOIN equipment e ON e.id = m.equipment_id
SET m.machine_ref = e.equipment_ref,
    m.description = e.description,
    m.workshop_id = e.workshop_id;

ALTER TABLE machine
    MODIFY COLUMN machine_ref VARCHAR(100) NOT NULL,
    MODIFY COLUMN description VARCHAR(255) NOT NULL,
    MODIFY COLUMN workshop_id INT NOT NULL,
    ADD CONSTRAINT fk_machine_workshop FOREIGN KEY (workshop_id)
        REFERENCES workshop (id) ON DELETE RESTRICT,
    DROP FOREIGN KEY fk_machine_equipment,
    DROP INDEX idx_machine_equipment,
    DROP COLUMN equipment_id;
