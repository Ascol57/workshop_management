CREATE TABLE operation_input (
    operation_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity_per_run DECIMAL(12, 3) NOT NULL,
    PRIMARY KEY (operation_id, product_id),
    CONSTRAINT chk_operation_input_quantity CHECK (quantity_per_run > 0),
    CONSTRAINT fk_operation_input_operation FOREIGN KEY (operation_id)
        REFERENCES operation (id) ON DELETE CASCADE,
    CONSTRAINT fk_operation_input_product FOREIGN KEY (product_id)
        REFERENCES product (id) ON DELETE RESTRICT,
    INDEX idx_operation_input_product (product_id)
) ENGINE = InnoDB;

CREATE TABLE operation_output (
    operation_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity_per_run DECIMAL(12, 3) NOT NULL,
    PRIMARY KEY (operation_id, product_id),
    CONSTRAINT chk_operation_output_quantity CHECK (quantity_per_run > 0),
    CONSTRAINT fk_operation_output_operation FOREIGN KEY (operation_id)
        REFERENCES operation (id) ON DELETE CASCADE,
    CONSTRAINT fk_operation_output_product FOREIGN KEY (product_id)
        REFERENCES product (id) ON DELETE RESTRICT,
    INDEX idx_operation_output_product (product_id)
) ENGINE = InnoDB;

ALTER TABLE specialized_goal
    ADD COLUMN target_runs INT NOT NULL DEFAULT 1,
    ADD CONSTRAINT chk_specialized_goal_target_runs CHECK (target_runs >= 0);

UPDATE specialized_goal sg
JOIN general_goal g ON g.id = sg.general_goal_id
SET sg.target_runs = g.target_quantity;

INSERT INTO operation_input (operation_id, product_id, quantity_per_run)
SELECT first_operation.id, pc.component_product_id, pc.quantity
FROM product_component pc
JOIN routing r ON r.product_id = pc.product_id
JOIN operation first_operation ON first_operation.routing_id = r.id
    AND first_operation.sequence_order = (
        SELECT MIN(op.sequence_order)
        FROM operation op
        WHERE op.routing_id = r.id
    )
ON DUPLICATE KEY UPDATE
    quantity_per_run = GREATEST(operation_input.quantity_per_run, VALUES(quantity_per_run));

INSERT IGNORE INTO operation_input (operation_id, product_id, quantity_per_run)
SELECT id, required_product_id, 1
FROM operation
WHERE required_product_id IS NOT NULL;

INSERT IGNORE INTO operation_output (operation_id, product_id, quantity_per_run)
SELECT last_operation.id, r.product_id, 1
FROM routing r
JOIN operation last_operation ON last_operation.routing_id = r.id
    AND last_operation.sequence_order = (
        SELECT MAX(op.sequence_order)
        FROM operation op
        WHERE op.routing_id = r.id
    );

DELETE pc
FROM product_component pc
WHERE EXISTS (
    SELECT 1
    FROM routing r
    JOIN operation op ON op.routing_id = r.id
        AND op.sequence_order = (
            SELECT MIN(first_op.sequence_order)
            FROM operation first_op
            WHERE first_op.routing_id = r.id
        )
    WHERE r.product_id = pc.product_id
);
