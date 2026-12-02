ALTER TABLE product
    ADD COLUMN product_type VARCHAR(20) NULL,
    ADD COLUMN unit VARCHAR(10) NOT NULL DEFAULT 'piece';

UPDATE product p
SET p.product_type = CASE
    WHEN EXISTS (
        SELECT 1 FROM routing r WHERE r.product_id = p.id
    ) AND EXISTS (
        SELECT 1
        FROM operation o
        JOIN routing operation_routing ON operation_routing.id = o.routing_id
        WHERE o.required_product_id = p.id
          AND operation_routing.product_id <> p.id
    ) THEN 'INTERMEDIATE'
    WHEN EXISTS (
        SELECT 1 FROM routing r WHERE r.product_id = p.id
    ) THEN 'FINISHED'
    WHEN EXISTS (
        SELECT 1 FROM operation o WHERE o.required_product_id = p.id
    ) THEN 'RAW'
    ELSE NULL
END;

ALTER TABLE product
    ADD CONSTRAINT chk_product_type
        CHECK (product_type IS NULL OR product_type IN ('RAW', 'INTERMEDIATE', 'FINISHED')),
    ADD CONSTRAINT chk_product_unit
        CHECK (unit IN ('piece', 'kg', 'g', 'L', 'm'));

CREATE TABLE IF NOT EXISTS product_component (
    product_id INT NOT NULL,
    component_product_id INT NOT NULL,
    quantity DECIMAL(12, 3) NOT NULL,
    PRIMARY KEY (product_id, component_product_id),
    CONSTRAINT chk_component_quantity CHECK (quantity > 0),
    CONSTRAINT fk_component_product FOREIGN KEY (product_id)
        REFERENCES product (id) ON DELETE CASCADE,
    CONSTRAINT fk_component_component FOREIGN KEY (component_product_id)
        REFERENCES product (id) ON DELETE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS purchase_order (
    id INT NOT NULL AUTO_INCREMENT,
    order_ref VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_purchase_order_ref UNIQUE (order_ref)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS purchase_order_line (
    id INT NOT NULL AUTO_INCREMENT,
    purchase_order_id INT NOT NULL,
    product_id INT NOT NULL,
    ordered_quantity DECIMAL(12, 3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_ordered_quantity CHECK (ordered_quantity > 0),
    CONSTRAINT fk_order_line_order FOREIGN KEY (purchase_order_id)
        REFERENCES purchase_order (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_line_product FOREIGN KEY (product_id)
        REFERENCES product (id) ON DELETE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS stock_movement (
    id INT NOT NULL AUTO_INCREMENT,
    product_id INT NULL,
    storage_location_id INT NOT NULL,
    movement_type VARCHAR(20) NOT NULL
        CHECK (movement_type IN ('OPENING', 'PURCHASE', 'CONSUMPTION', 'PRODUCTION', 'ADJUSTMENT')),
    quantity DECIMAL(12, 3) NOT NULL,
    reference VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_movement_quantity CHECK (quantity <> 0),
    CONSTRAINT fk_movement_product FOREIGN KEY (product_id)
        REFERENCES product (id) ON DELETE RESTRICT,
    CONSTRAINT fk_movement_location FOREIGN KEY (storage_location_id)
        REFERENCES storage_location (id) ON DELETE RESTRICT,
    INDEX idx_stock_movement_product_location (product_id, storage_location_id, created_at)
) ENGINE = InnoDB;

ALTER TABLE stock_movement
    ADD COLUMN purchase_order_line_id INT NULL,
    ADD CONSTRAINT fk_movement_order_line FOREIGN KEY (purchase_order_line_id)
        REFERENCES purchase_order_line (id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_movement_source CHECK (
        (purchase_order_line_id IS NULL AND product_id IS NOT NULL
            AND movement_type <> 'PURCHASE')
        OR (purchase_order_line_id IS NOT NULL AND product_id IS NULL
            AND movement_type = 'PURCHASE' AND quantity > 0)
    );

CREATE OR REPLACE VIEW stock_movement_detail AS
SELECT sm.id, sm.product_id, sm.storage_location_id, sm.movement_type,
       sm.quantity, sm.reference, sm.created_at, sm.purchase_order_line_id
FROM stock_movement sm
WHERE sm.product_id IS NOT NULL
UNION ALL
SELECT sm.id, pol.product_id, sm.storage_location_id, sm.movement_type,
       sm.quantity, sm.reference, sm.created_at, sm.purchase_order_line_id
FROM stock_movement sm
JOIN purchase_order_line pol ON pol.id = sm.purchase_order_line_id
WHERE sm.product_id IS NULL;

INSERT INTO stock_movement
    (product_id, storage_location_id, movement_type, quantity, reference)
SELECT product_id, storage_location_id, 'OPENING', COUNT(*), 'Migration 014'
FROM piece
WHERE status IN ('AVAILABLE', 'COMPLETED') AND storage_location_id IS NOT NULL
  AND current_operation_id IS NULL
GROUP BY product_id, storage_location_id;

INSERT INTO purchase_order (order_ref)
SELECT CONCAT('LEGACY-', product_id)
FROM piece
WHERE status = 'ORDERED'
GROUP BY product_id;

INSERT INTO purchase_order_line (purchase_order_id, product_id, ordered_quantity)
SELECT po.id, p.product_id, COUNT(*)
FROM piece p
JOIN purchase_order po ON po.order_ref = CONCAT('LEGACY-', p.product_id)
WHERE p.status = 'ORDERED'
GROUP BY po.id, p.product_id;
