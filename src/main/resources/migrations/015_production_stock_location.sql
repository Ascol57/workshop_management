ALTER TABLE general_goal
    ADD COLUMN output_storage_location_id INT NULL,
    ADD CONSTRAINT fk_general_goal_output_location FOREIGN KEY (output_storage_location_id)
        REFERENCES storage_location (id) ON DELETE RESTRICT;
