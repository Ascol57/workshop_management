package fr.insa.crusche.webui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RoutingPlanServiceTest {

    @Test
    void roundsRunsUpWhenAnOperationProducesSeveralUnits() {
        List<RoutingPlanService.OperationFlow> operations = List.of(
            new RoutingPlanService.OperationFlow(10, List.of(
                new RoutingPlanService.FlowLine(1, 1)),
                List.of(new RoutingPlanService.FlowLine(2, 2)))
        );

        assertEquals(Map.of(10, 3),
            RoutingPlanService.calculateTaskRuns(2, 5, operations));
    }

    @Test
    void propagatesDemandBackThroughIntermediateOutputs() {
        List<RoutingPlanService.OperationFlow> operations = List.of(
            new RoutingPlanService.OperationFlow(10, List.of(
                new RoutingPlanService.FlowLine(1, 1)),
                List.of(new RoutingPlanService.FlowLine(2, 2))),
            new RoutingPlanService.OperationFlow(20, List.of(
                new RoutingPlanService.FlowLine(2, 3)),
                List.of(new RoutingPlanService.FlowLine(3, 1)))
        );

        assertEquals(Map.of(10, 3, 20, 2),
            RoutingPlanService.calculateTaskRuns(3, 2, operations));
    }
}
