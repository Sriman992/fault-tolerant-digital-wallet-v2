
package com.wallet.gateway;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest(
    classes = SoAprojectApiGatewayApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "spring.cloud.gateway.discovery.locator.enabled=false"
    }
)

class ApiGatewayRouteTest {

    @Autowired
    private RouteDefinitionLocator routeDefinitionLocator;

    private Map<String, RouteDefinition> getRoutes() {

        List<RouteDefinition> routes =
                routeDefinitionLocator.getRouteDefinitions()
                        .collectList()
                        .block();

        assertNotNull(routes);

        return routes.stream().collect(
                Collectors.toMap(
                        RouteDefinition::getId,
                        route -> route
                )
        );
    }

    @Test
    void authServiceRouteIsConfigured() {

        Map<String, RouteDefinition> routes = getRoutes();

        RouteDefinition route = routes.get("auth-service");

        assertNotNull(route);
        assertEquals(
                "SOAPROJECT-AUTH-SERVICE",
                route.getUri().getHost()
        );

        assertEquals(
                "Path",
                route.getPredicates().get(0).getName()
        );

        assertTrue(
                route.getPredicates().get(0).getArgs()
                        .containsValue("/auth/**")
        );
    }

    @Test
    void authProfileRouteIsConfigured() {

        Map<String, RouteDefinition> routes = getRoutes();

        RouteDefinition route = routes.get("auth-profile");

        assertNotNull(route);

        assertEquals(
                "SOAPROJECT-AUTH-SERVICE",
                route.getUri().getHost()
        );

        assertTrue(
                route.getFilters().stream()
                        .anyMatch(filter ->
                                filter.getName().equals("RewritePath"))
        );
    }

    @Test
    void walletServiceRouteIsConfigured() {

        Map<String, RouteDefinition> routes = getRoutes();

        RouteDefinition route = routes.get("wallet-service");

        assertNotNull(route);

        assertEquals(
                "SOAPROJECT-WALLET-SERVICE",
                route.getUri().getHost()
        );

        assertTrue(
                route.getPredicates().get(0).getArgs()
                        .containsValue("/wallet/**")
        );
    }

    @Test
    void transactionServiceRouteIsConfigured() {

        Map<String, RouteDefinition> routes = getRoutes();

        RouteDefinition route = routes.get("transaction-service");

        assertNotNull(route);

        assertEquals(
                "SOAPROJECT-TRANSACTION-SERVICE",
                route.getUri().getHost()
        );

        assertTrue(
                route.getPredicates().get(0).getArgs()
                        .containsValue("/transactions/**")
        );
    }

    @Test
    void ledgerRouteIsNotConfigured() {

        Map<String, RouteDefinition> routes = getRoutes();

        assertFalse(routes.containsKey("ledger-service"));
    }
}
