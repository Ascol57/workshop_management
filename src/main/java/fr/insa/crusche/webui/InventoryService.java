package fr.insa.crusche.webui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class InventoryService {

    private InventoryService() {
    }

    static void changeStock(Connection connection, int productId, int locationId,
                            double delta, String movementType, String reference)
            throws SQLException {
        changeStock(connection, productId, locationId, delta, movementType, reference, null);
    }

    static void changeStock(Connection connection, int productId, int locationId,
                            double delta, String movementType, String reference,
                            Integer purchaseOrderLineId) throws SQLException {
        lockProduct(connection, productId);
        if (purchaseOrderLineId != null) {
            if (!"PURCHASE".equals(movementType) || delta <= 0) {
                throw new IllegalArgumentException(I18n.t("Données invalides"));
            }
            try (PreparedStatement line = connection.prepareStatement(
                    "SELECT product_id FROM purchase_order_line WHERE id = ? FOR UPDATE")) {
                line.setInt(1, purchaseOrderLineId);
                try (ResultSet result = line.executeQuery()) {
                    if (!result.next() || result.getInt("product_id") != productId) {
                        throw new IllegalArgumentException(I18n.t("Commande introuvable"));
                    }
                }
            }
        } else if ("PURCHASE".equals(movementType)) {
            throw new IllegalArgumentException(I18n.t("Données invalides"));
        }
        try (PreparedStatement location = connection.prepareStatement(
                "SELECT id FROM storage_location WHERE id = ? FOR UPDATE")) {
            location.setInt(1, locationId);
            try (ResultSet result = location.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(I18n.t("Emplacement introuvable"));
                }
            }
        }
        double current = stockAtLocation(connection, productId, locationId);
        if (current + delta < -0.0001) {
            throw new IllegalArgumentException(I18n.t("Le stock ne peut pas devenir négatif"));
        }
        if (delta > 0) {
            try (PreparedStatement capacity = connection.prepareStatement("""
                    SELECT max_quantity FROM storage_capacity
                    WHERE product_id = ? AND storage_location_id = ?
                    """)) {
                capacity.setInt(1, productId);
                capacity.setInt(2, locationId);
                try (ResultSet result = capacity.executeQuery()) {
                    if (result.next() && current + delta > result.getDouble(1)) {
                        throw new IllegalArgumentException(I18n.t("La capacité est insuffisante"));
                    }
                }
            }
        }

        try (PreparedStatement movement = connection.prepareStatement("""
                INSERT INTO stock_movement
                    (product_id, storage_location_id, movement_type, quantity, reference,
                     purchase_order_line_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            if (purchaseOrderLineId == null) {
                movement.setInt(1, productId);
            } else {
                movement.setNull(1, java.sql.Types.INTEGER);
            }
            movement.setInt(2, locationId);
            movement.setString(3, movementType);
            movement.setDouble(4, delta);
            movement.setString(5, reference == null || reference.isBlank() ? null : reference);
            if (purchaseOrderLineId == null) {
                movement.setNull(6, java.sql.Types.INTEGER);
            } else {
                movement.setInt(6, purchaseOrderLineId);
            }
            movement.executeUpdate();
        }
    }

    static void consumeOperationInputs(Connection connection, int operationId,
                                       double runQuantity, String reference)
            throws SQLException {
        List<OperationInput> inputs = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT oi.product_id, p.code, oi.quantity_per_run
                FROM operation_input oi
                JOIN product p ON p.id = oi.product_id
                WHERE oi.operation_id = ?
                ORDER BY oi.product_id
                FOR UPDATE
                """)) {
            query.setInt(1, operationId);
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    inputs.add(new OperationInput(result.getInt("product_id"),
                        result.getString("code"),
                        result.getDouble("quantity_per_run") * runQuantity));
                }
            }
        }

        for (OperationInput input : inputs) {
            double remaining = input.quantity();
            lockProduct(connection, input.productId());
            List<Map<String, Object>> balances = new ArrayList<>();
            double available = 0;
            try (PreparedStatement query = connection.prepareStatement("""
                    SELECT storage_location_id, SUM(quantity) AS quantity
                    FROM stock_movement_detail
                    WHERE product_id = ?
                    GROUP BY storage_location_id
                    HAVING SUM(quantity) > 0
                    ORDER BY storage_location_id
                    """)) {
                query.setInt(1, input.productId());
                try (ResultSet result = query.executeQuery()) {
                    while (result.next()) {
                        double quantity = result.getDouble("quantity");
                        available += quantity;
                        balances.add(Map.of(
                            "location_id", result.getInt("storage_location_id"),
                            "quantity", quantity));
                    }
                }
            }
            if (available + 0.0001 < remaining) {
                throw new IllegalStateException(I18n.t("Stock insuffisant pour le composant")
                    + " " + input.code() + " (" + remaining + " / " + available + ")");
            }
            for (Map<String, Object> balance : balances) {
                if (remaining <= 0.0001) {
                    break;
                }
                double quantity = ((Number) balance.get("quantity")).doubleValue();
                double used = Math.min(quantity, remaining);
                changeStock(connection, input.productId(),
                    ((Number) balance.get("location_id")).intValue(), -used,
                    "CONSUMPTION", reference);
                remaining -= used;
            }
        }
    }

    private record OperationInput(int productId, String code, double quantity) {
    }

    private static double stockAtLocation(Connection connection, int productId, int locationId)
            throws SQLException {
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT COALESCE(SUM(quantity), 0)
                FROM stock_movement_detail
                WHERE product_id = ? AND storage_location_id = ?
                """)) {
            query.setInt(1, productId);
            query.setInt(2, locationId);
            try (ResultSet result = query.executeQuery()) {
                result.next();
                return result.getDouble(1);
            }
        }
    }

    private static void lockProduct(Connection connection, int productId) throws SQLException {
        try (PreparedStatement lock = connection.prepareStatement(
                "SELECT id FROM product WHERE id = ? FOR UPDATE")) {
            lock.setInt(1, productId);
            try (ResultSet result = lock.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(I18n.t("Produit introuvable"));
                }
            }
        }
    }
}
