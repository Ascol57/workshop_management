package fr.insa.crusche.webui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RoutingPlanService {

    private RoutingPlanService() {
    }

    static Map<Integer, Integer> calculateTaskRuns(Connection connection, int routingId,
                                                   int productId, int targetQuantity)
            throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT product_id FROM routing WHERE id = ?")) {
            query.setInt(1, routingId);
            try (ResultSet result = query.executeQuery()) {
                if (!result.next() || result.getInt("product_id") != productId) {
                    throw new IllegalArgumentException(I18n.t(
                        "La gamme sélectionnée ne fabrique pas ce produit."));
                }
            }
        }
        List<OperationFlow> operations = loadOperations(connection, routingId);
        if (operations.isEmpty()) {
            throw new IllegalArgumentException(I18n.t("La gamme doit contenir au moins une étape."));
        }
        return calculateTaskRuns(productId, targetQuantity, operations);
    }

    static Map<Integer, Integer> calculateTaskRuns(int productId, int targetQuantity,
                                                   List<OperationFlow> operations) {
        if (targetQuantity < 1) {
            throw new IllegalArgumentException(I18n.t("La quantité à produire doit être positive."));
        }
        if (operations.isEmpty()) {
            throw new IllegalArgumentException(I18n.t("La gamme doit contenir au moins une étape."));
        }
        OperationFlow lastOperation = operations.get(operations.size() - 1);
        if (lastOperation.outputs().stream().noneMatch(output -> output.productId() == productId)) {
            throw new IllegalArgumentException(I18n.t(
                "La dernière étape doit produire le produit de la gamme."));
        }
        if (operations.stream().anyMatch(operation -> operation.outputs().isEmpty())) {
            Map<Integer, Integer> legacyPlan = new LinkedHashMap<>();
            operations.forEach(operation -> legacyPlan.put(operation.id(), targetQuantity));
            return legacyPlan;
        }

        Map<Integer, Integer> producerByProduct = new HashMap<>();
        Map<Integer, Integer> operationIndexById = new HashMap<>();
        for (int index = 0; index < operations.size(); index++) {
            OperationFlow operation = operations.get(index);
            operationIndexById.put(operation.id(), index);
            for (FlowLine output : operation.outputs()) {
                Integer previousProducer = producerByProduct.putIfAbsent(output.productId(),
                    operation.id());
                if (previousProducer != null && previousProducer != operation.id()) {
                    throw new IllegalArgumentException(I18n.t(
                        "Un produit ne peut être fabriqué que par une étape de cette gamme."));
                }
            }
        }
        Integer finalProducer = producerByProduct.get(productId);
        if (finalProducer == null
                || finalProducer != operations.get(operations.size() - 1).id()) {
            throw new IllegalArgumentException(I18n.t(
                "La dernière étape doit produire le produit de la gamme."));
        }

        Map<Integer, Double> demand = new HashMap<>();
        demand.put(productId, (double) targetQuantity);
        Map<Integer, Integer> plannedRuns = new LinkedHashMap<>();
        for (int index = operations.size() - 1; index >= 0; index--) {
            OperationFlow operation = operations.get(index);
            int runs = runsNeeded(operation.outputs(), demand);
            plannedRuns.put(operation.id(), runs);

            for (FlowLine input : operation.inputs()) {
                Integer producerId = producerByProduct.get(input.productId());
                if (producerId == null) {
                    continue;
                }
                Integer producerIndex = operationIndexById.get(producerId);
                if (producerIndex >= index) {
                    throw new IllegalArgumentException(I18n.t(
                        "Les matières d'une étape doivent être produites par une étape précédente."));
                }
                demand.merge(input.productId(), input.quantity() * runs, Double::sum);
            }
        }
        return plannedRuns;
    }

    private static int runsNeeded(List<FlowLine> outputs, Map<Integer, Double> demand) {
        double requiredRuns = 0;
        for (FlowLine output : outputs) {
            double productDemand = demand.getOrDefault(output.productId(), 0.0);
            requiredRuns = Math.max(requiredRuns, productDemand / output.quantity());
        }
        if (requiredRuns > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(I18n.t("Quantité de production trop élevée."));
        }
        return (int) Math.ceil(requiredRuns - 0.0000001);
    }

    private static List<OperationFlow> loadOperations(Connection connection, int routingId)
            throws SQLException {
        List<Integer> operationIds = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement("""
                SELECT id
                FROM operation
                WHERE routing_id = ?
                ORDER BY sequence_order, id
                """)) {
            query.setInt(1, routingId);
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    operationIds.add(result.getInt("id"));
                }
            }
        }

        List<OperationFlow> operations = new ArrayList<>();
        for (int operationId : operationIds) {
            List<FlowLine> inputs = loadLines(connection, """
                SELECT product_id, quantity_per_run
                FROM operation_input
                WHERE operation_id = ?
                ORDER BY product_id
                """, operationId);
            List<FlowLine> outputs = loadLines(connection, """
                SELECT product_id, quantity_per_run
                FROM operation_output
                WHERE operation_id = ?
                ORDER BY product_id
                """, operationId);
            operations.add(new OperationFlow(operationId, inputs, outputs));
        }
        return operations;
    }

    private static List<FlowLine> loadLines(Connection connection, String sql, int operationId)
            throws SQLException {
        List<FlowLine> lines = new ArrayList<>();
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setInt(1, operationId);
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    lines.add(new FlowLine(result.getInt("product_id"),
                        result.getDouble("quantity_per_run")));
                }
            }
        }
        return lines;
    }

    record FlowLine(int productId, double quantity) {
    }

    record OperationFlow(int id, List<FlowLine> inputs, List<FlowLine> outputs) {
    }
}
