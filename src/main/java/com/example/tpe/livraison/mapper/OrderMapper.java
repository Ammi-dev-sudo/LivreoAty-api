package com.example.tpe.livraison.mapper;

import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.Package;
import java.util.List;

public final class OrderMapper {

    private OrderMapper() {
    }

    public static OrderResponse toResponse(DeliveryOrder order) {
        if (order == null) {
            return null;
        }
        Package colis = order.colis();
        return new OrderResponse(order.id(), order.number(), order.client(), order.pickupAddress(),
                order.deliveryAddress(), order.weight(), order.distance(), order.price(), order.status(),
                order.priority(), order.deliverer(), order.receiver(), order.createdAt(), order.entreprise(),
                order.objet(), order.zone(), order.expectedDate(), order.pickupDateTime(), order.deliveryDateTime(),
                order.clientRef() != null ? order.clientRef().id() : null,
                order.entrepriseRef() != null ? order.entrepriseRef().id() : null,
                order.delivererRef() != null ? order.delivererRef().id() : null,
                colis != null ? colis.quantity() : 1, colis != null && colis.isFragile());
    }

    public static List<OrderResponse> toResponseList(List<DeliveryOrder> orders) {
        return orders.stream().map(OrderMapper::toResponse).toList();
    }
}