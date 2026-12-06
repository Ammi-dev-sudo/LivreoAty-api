package com.example.tpe.livraison.util;

import com.example.tpe.livraison.entity.OrderStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class OrderStatusFlow {

    private static final Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = new EnumMap<>(OrderStatus.class);

    private static final Map<OrderStatus, Set<OrderStatus>> DELIVERER_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        TRANSITIONS.put(OrderStatus.CREEE, EnumSet.of(OrderStatus.ASSIGNEE, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.EN_ATTENTE, EnumSet.of(OrderStatus.CONFIRMEE, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.CONFIRMEE, EnumSet.of(OrderStatus.ASSIGNEE, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.ASSIGNEE,
                EnumSet.of(OrderStatus.PRISE_EN_CHARGE, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.PRISE_EN_CHARGE,
                EnumSet.of(OrderStatus.EN_TRANSIT, OrderStatus.ECHEC_LIVRAISON, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.EN_TRANSIT, EnumSet.of(OrderStatus.ECHEC_LIVRAISON));
        TRANSITIONS.put(OrderStatus.ECHEC_LIVRAISON, EnumSet.of(OrderStatus.RETOURNEE, OrderStatus.ANNULEE));
        TRANSITIONS.put(OrderStatus.LIVREE, EnumSet.noneOf(OrderStatus.class));
        TRANSITIONS.put(OrderStatus.RETOURNEE, EnumSet.noneOf(OrderStatus.class));
        TRANSITIONS.put(OrderStatus.ANNULEE, EnumSet.noneOf(OrderStatus.class));

        DELIVERER_TRANSITIONS.put(OrderStatus.ASSIGNEE, EnumSet.of(OrderStatus.PRISE_EN_CHARGE));
        DELIVERER_TRANSITIONS.put(OrderStatus.PRISE_EN_CHARGE, EnumSet.of(OrderStatus.EN_TRANSIT));
        DELIVERER_TRANSITIONS.put(OrderStatus.EN_TRANSIT, EnumSet.of(OrderStatus.ECHEC_LIVRAISON));
    }

    private OrderStatusFlow() {
    }

    public static boolean isTransitionAllowed(OrderStatus from, OrderStatus to) {
        return TRANSITIONS.getOrDefault(from, EnumSet.noneOf(OrderStatus.class)).contains(to);
    }

    public static boolean isDelivererTransitionAllowed(OrderStatus from, OrderStatus to) {
        return DELIVERER_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(OrderStatus.class)).contains(to);
    }
}