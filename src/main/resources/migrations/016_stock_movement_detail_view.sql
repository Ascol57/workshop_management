ALTER TABLE stock_movement
    MODIFY COLUMN product_id INT NULL;

UPDATE stock_movement sm
JOIN purchase_order_line pol ON pol.id = sm.purchase_order_line_id
SET sm.product_id = NULL
WHERE sm.movement_type = 'PURCHASE'
  AND sm.product_id = pol.product_id;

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
