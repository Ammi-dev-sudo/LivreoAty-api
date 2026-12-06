package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.request.CreateDeliveryRequest;
import com.example.tpe.livraison.dto.request.CreateOrderRequest;
import com.example.tpe.livraison.dto.request.DeliveryProofRequest;
import com.example.tpe.livraison.dto.response.LiveMissionResponse;
import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.dto.response.TrackingResponse;
import com.example.tpe.livraison.entity.Bid;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.entity.User;
import java.util.List;

public interface DeliveryService {

    OrderResponse create(CreateOrderRequest request);

    OrderResponse create(CreateOrderRequest request, User actor);

    PageResponse<OrderResponse> list(String search, OrderStatus status, OrderPriority priority, Long delivererId,
            String zone, int page, int size, String sortBy, String sortDir);

    PageResponse<OrderResponse> list(String search, OrderStatus status, OrderPriority priority, Long delivererId,
            String zone, int page, int size, String sortBy, String sortDir, Long clientId, Long companyId);

    OrderResponse getById(Long id);

    DeliveryOrder getEntity(Long id);

    String confirmationCode(Long orderId, User actor);

    // --- Parcours métier commun (marketplace client/entreprise/livreur) ---

    DeliveryOrder createRequest(User client, CreateDeliveryRequest request);

    List<DeliveryOrder> clientOrders(User client);

    List<DeliveryOrder> companyOrders(User company);

    List<DeliveryOrder> delivererOrders(Deliverer deliverer);

    List<DeliveryOrder> delivererHistory(Deliverer deliverer);

    DeliveryOrder confirm(User company, Long orderId);

    List<Deliverer> availableDeliverers();

    List<DeliveryOrder> openBidOrders(Deliverer deliverer);

    Bid proposeBid(Deliverer deliverer, Long orderId, double priceAr);

    List<Bid> bidsFor(Long orderId);

    DeliveryOrder acceptBid(User company, Long orderId, Long bidId);

    DeliveryOrder transitionDeliverer(Deliverer deliverer, Long orderId, OrderStatus target);

    DeliveryOrder deliver(Deliverer deliverer, Long orderId, String receiver, String confirmationCode, String comment);

    DeliveryOrder cancel(User actor, Long orderId);

    List<TrackingResponse> tracking(Long id);

    List<TrackingEvent> trackingEntities(Long id);

    List<OrderResponse> myOrders(User user);

    OrderResponse assign(Long id);

    DeliveryOrder assignTo(Long orderId, Long delivererId);

    OrderResponse pickup(Long id);

    OrderResponse start(Long id);

    OrderResponse transition(Long id, OrderStatus target);

    DeliveryOrder transitionDeliverer(Long id, OrderStatus target);

    void reserveDeliverer(Deliverer deliverer);

    void releaseDeliverer(Deliverer deliverer);

    OrderResponse cancel(Long id);

    OrderResponse deliver(Long id, DeliveryProofRequest proof);

    long count();

    long countByStatus(OrderStatus status);

    List<DeliveryOrder> activeOrders();

    List<LiveMissionResponse> liveMissions();

    List<LiveMissionResponse> liveMissions(User actor);
}