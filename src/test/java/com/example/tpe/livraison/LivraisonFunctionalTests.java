package com.example.tpe.livraison;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.tpe.livraison.dto.request.CreateDelivererRequest;
import com.example.tpe.livraison.dto.request.CreateIncidentRequest;
import com.example.tpe.livraison.dto.request.CreateOrderRequest;
import com.example.tpe.livraison.dto.request.DeliveryProofRequest;
import com.example.tpe.livraison.dto.request.UpdateDelivererRequest;
import com.example.tpe.livraison.dto.response.DelivererResponse;
import com.example.tpe.livraison.dto.response.LiveMissionResponse;
import com.example.tpe.livraison.dto.response.OrderResponse;
import com.example.tpe.livraison.dto.response.StatisticsResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.UserRepository;
import com.example.tpe.livraison.service.DelivererService;
import com.example.tpe.livraison.service.DeliveryService;
import com.example.tpe.livraison.service.IncidentService;
import com.example.tpe.livraison.service.StatisticsService;
import com.example.tpe.livraison.service.TrackingService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LivraisonFunctionalTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DeliveryService deliveryService;

    @Autowired
    private DelivererService delivererService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private DelivererRepository delivererRepository;

    @Autowired
    private IncidentService incidentService;

    @Autowired
    private TrackingService trackingService;

    @Autowired
    private StatisticsService statisticsService;

    private User client() {
        return userRepository.findByEmail("client1").orElseThrow();
    }

    private User company() {
        return userRepository.findByEmail("entreprise1").orElseThrow();
    }

    private CreateOrderRequest order(double weight, double volume) {
        return new CreateOrderRequest("Marie Petit", "Analakely, Antananarivo 101", "Anosy, Antananarivo 101",
                weight, 4.0, volume, OrderPriority.NORMALE, null, "Colis express", 1, false, null, null, "Jean",
                null, null, null, null);
    }

    private DelivererResponse newDeliverer(String phone, int maxCapacity, double maxWeight, double maxVolume) {
        return delivererService.create(new CreateDelivererRequest("Rina", "Rabary", phone, "Utilitaire", "Analakely",
                maxCapacity, maxWeight, maxVolume, -18.91, 47.52, 4.5));
    }

    @Test
    void createOrder_linksActor_buildsColis_withDateAndPackingDetails() {
        User client = client();
        LocalDate date = LocalDate.now().plusDays(2);
        CreateOrderRequest r = new CreateOrderRequest(client.fullName(), "Rue 1", "Rue 2", 12.0, 5.0, 0.4,
                OrderPriority.URGENTE, "Centre", "Verrerie fragile", 3, true, date, LocalTime.of(9, 30), "Moi",
                null, null, null, null);

        OrderResponse response = deliveryService.create(r, client);

        assertThat(response.clientId()).isEqualTo(client.id());
        assertThat(response.objet()).isEqualTo("Verrerie fragile");
        assertThat(response.quantity()).isEqualTo(3);
        assertThat(response.fragile()).isTrue();
        assertThat(response.expectedDate()).isEqualTo(date);

        DeliveryOrder stored = orderRepository.findById(response.id()).orElseThrow();
        assertThat(stored.clientRef().id()).isEqualTo(client.id());
        assertThat(stored.colis()).isNotNull();
        assertThat(stored.colis().quantity()).isEqualTo(3);
        assertThat(stored.colis().isFragile()).isTrue();
        assertThat(stored.colis().weight()).isEqualTo(12.0);
        assertThat(stored.colis().volume()).isEqualTo(0.4);
        assertThat(stored.pickupDateTime().toLocalDate()).isEqualTo(date);
        assertThat(stored.pickupDateTime().toLocalTime()).isEqualTo(LocalTime.of(9, 30));
    }

    @Test
    void assign_honoursDelivererCapacity() {
        newDeliverer("+261 34 555 55 55", 1, 60.0, 0.4);

        OrderResponse small = deliveryService.create(order(5.0, 0.1));
        OrderResponse assigned = deliveryService.assign(small.id());
        assertThat(assigned.status()).isEqualTo(OrderStatus.ASSIGNEE);
        assertThat(assigned.deliverer()).isNotBlank();

        OrderResponse huge = deliveryService.create(new CreateOrderRequest("Marie Petit", "A", "B", 900.0, 4.0, 0.2,
                OrderPriority.NORMALE, null, "Colis lourd", 1, false, null, null, null, null, null, null, null));
        assertThatThrownBy(() -> deliveryService.assign(huge.id()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void assign_rejectsOverloadWhenAllDeliverersFull() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setCurrentLoad(d.maxCapacity());
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 666 66 66", 1, 60.0, 0.4);

        OrderResponse first = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        assertThat(first.status()).isEqualTo(OrderStatus.ASSIGNEE);

        assertThatThrownBy(() -> deliveryService.assign(deliveryService.create(order(6.0, 0.1)).id()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void assign_reusesDelivererWhileCapacityRemains() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 999 99 99", 2, 100.0, 1.0);

        assertThat(deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id()).status())
                .isEqualTo(OrderStatus.ASSIGNEE);
        assertThat(deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id()).status())
                .isEqualTo(OrderStatus.ASSIGNEE);
        assertThatThrownBy(() -> deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id()))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void releaseDeliverer_preservesPauseStatus() {
        DelivererResponse created = newDeliverer("+261 34 222 22 22", 3, 100.0, 1.0);
        Deliverer d = delivererRepository.findById(created.id()).orElseThrow();
        d.setStatus(DelivererStatus.PAUSE);
        d.setCurrentLoad(1);
        delivererRepository.save(d);

        deliveryService.releaseDeliverer(d);

        assertThat(delivererRepository.findById(created.id()).orElseThrow().status())
                .isEqualTo(DelivererStatus.PAUSE);
    }

    @Test
    void incident_requiresAssignedDeliverer_andResolutionText() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 333 33 33", 3, 100.0, 1.0);
        OrderResponse assigned = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        Deliverer assignedDeliverer = orderRepository.findById(assigned.id()).orElseThrow().delivererRef();

        Deliverer other = new Deliverer(null, "X", "Y", "+261 34 444 44 44", "Vélo", "Centre",
                DelivererStatus.DISPONIBLE, 3, 0, 4.0, true);
        delivererRepository.save(other);

        assertThatThrownBy(() -> incidentService.create(assigned.id(), other,
                new CreateIncidentRequest(IncidentType.CLIENT_ABSENT, null, "Client absent")))
                .isInstanceOf(BusinessException.class);

        var incident = incidentService.create(assigned.id(), assignedDeliverer,
                new CreateIncidentRequest(IncidentType.CLIENT_ABSENT, null, "Client absent"));
        assertThatThrownBy(() -> incidentService.resolve(incident.id(), "  "))
                .isInstanceOf(BusinessException.class);
        assertThat(incidentService.resolve(incident.id(), "Client rappelé et colis remis").status().name())
                .isEqualTo("RESOLU");
    }

    @Test
    void tracking_recordsMeasuredTraveledDistance() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 121 21 21", 3, 100.0, 1.0);
        OrderResponse assigned = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        deliveryService.transition(assigned.id(), OrderStatus.PRISE_EN_CHARGE);
        Deliverer deliverer = orderRepository.findById(assigned.id()).orElseThrow().delivererRef();

        trackingService.recordPosition(assigned.id(), deliverer, -18.9085, 47.5255);
        trackingService.recordPosition(assigned.id(), deliverer, -18.9160, 47.5200);

        assertThat(orderRepository.findById(assigned.id()).orElseThrow().traveledDistance()).isGreaterThan(0);
    }

    @Test
    void liveMissions_exposesLastRealGpsPositionAndRestrictsClientVisibility() {
        DeliveryOrder mission = orderRepository.findByNumber("CMD-TANA-01").orElseThrow();
        Deliverer deliverer = mission.delivererRef();
        LocalDateTime before = LocalDateTime.now().minusSeconds(1);

        trackingService.recordPosition(mission.id(), deliverer, -18.9090, 47.5260);

        LiveMissionResponse exposed = deliveryService.liveMissions(client()).stream()
                .filter(item -> item.orderId().equals(mission.id()))
                .findFirst()
                .orElseThrow();
        assertThat(exposed.lastLatitude()).isEqualTo(-18.9090);
        assertThat(exposed.lastLongitude()).isEqualTo(47.5260);
        assertThat(exposed.lastPositionAt()).isNotNull().isAfter(before);

        User otherClient = userRepository.findByEmail("client2").orElseThrow();
        assertThat(deliveryService.liveMissions(otherClient))
                .noneMatch(item -> item.orderId().equals(mission.id()));
    }

    @Test
    void tracking_rejectsOutOfRangeCoordinates() {
        DeliveryOrder mission = orderRepository.findByNumber("CMD-TANA-01").orElseThrow();
        Deliverer deliverer = mission.delivererRef();

        assertThatThrownBy(() -> trackingService.recordPosition(mission.id(), deliverer, 95.0, 47.5))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> trackingService.recordPosition(mission.id(), deliverer, -18.9, 181.0))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void tracking_requiresAssignedDelivererProfile() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 131 31 31", 3, 100.0, 1.0);
        OrderResponse assigned = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        deliveryService.transition(assigned.id(), OrderStatus.PRISE_EN_CHARGE);
        Deliverer deliverer = orderRepository.findById(assigned.id()).orElseThrow().delivererRef();

        Deliverer other = new Deliverer(null, "X", "Y", "+261 34 141 41 41", "Vélo", "Centre",
                DelivererStatus.DISPONIBLE, 3, 0, 4.0, true);
        delivererRepository.save(other);

        assertThatThrownBy(() -> trackingService.recordPosition(assigned.id(), null, -18.9, 47.5))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> trackingService.recordPosition(assigned.id(), other, -18.9, 47.5))
                .isInstanceOf(BusinessException.class);

        deliveryService.transition(assigned.id(), OrderStatus.EN_TRANSIT);
        assertThatThrownBy(() -> trackingService.markDeparted(assigned.id(), other))
                .isInstanceOf(BusinessException.class);
        trackingService.markDeparted(assigned.id(), deliverer);
    }

    @Test
    void deliveredOrder_keepsDelivererBusyUntilLastOrder() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 151 51 51", 2, 100.0, 1.0);

        OrderResponse first = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        Deliverer busy = orderRepository.findById(first.id()).orElseThrow().delivererRef();
        assertThat(busy.currentLoad()).isEqualTo(2);

        deliveryService.transition(first.id(), OrderStatus.PRISE_EN_CHARGE);
        deliveryService.transition(first.id(), OrderStatus.EN_TRANSIT);
        String code = orderRepository.findById(first.id()).orElseThrow().confirmationCode();
        deliveryService.deliver(first.id(), new DeliveryProofRequest("Récepteur", code, "ok"));

        Deliverer after = delivererRepository.findById(busy.id()).orElseThrow();
        assertThat(after.currentLoad()).isEqualTo(1);
        assertThat(after.status()).isEqualTo(DelivererStatus.EN_LIVRAISON);
    }

    @Test
    void deliver_rejectsWrongConfirmationCode() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 161 61 61", 3, 100.0, 1.0);

        OrderResponse assigned = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        deliveryService.transition(assigned.id(), OrderStatus.PRISE_EN_CHARGE);
        deliveryService.transition(assigned.id(), OrderStatus.EN_TRANSIT);
        String code = orderRepository.findById(assigned.id()).orElseThrow().confirmationCode();
        assertThat(code).isNotBlank();

        String wrong = "999999".equals(code) ? "000000" : "999999";
        assertThatThrownBy(() -> deliveryService.deliver(assigned.id(),
                new DeliveryProofRequest("Récepteur", wrong, "mauvais code")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("incorrect");
    }

    @Test
    void returnedOrder_releasesDelivererCapacity() {
        for (Deliverer d : delivererRepository.findAll()) {
            d.setStatus(DelivererStatus.INDISPONIBLE);
            delivererRepository.save(d);
        }
        newDeliverer("+261 34 161 61 61", 3, 100.0, 1.0);

        OrderResponse assigned = deliveryService.assign(deliveryService.create(order(5.0, 0.1)).id());
        Deliverer deliverer = orderRepository.findById(assigned.id()).orElseThrow().delivererRef();

        deliveryService.transition(assigned.id(), OrderStatus.PRISE_EN_CHARGE);
        deliveryService.transition(assigned.id(), OrderStatus.EN_TRANSIT);
        deliveryService.transition(assigned.id(), OrderStatus.ECHEC_LIVRAISON);
        assertThat(delivererRepository.findById(deliverer.id()).orElseThrow().currentLoad()).isEqualTo(1);

        deliveryService.transition(assigned.id(), OrderStatus.RETOURNEE);
        Deliverer after = delivererRepository.findById(deliverer.id()).orElseThrow();
        assertThat(after.currentLoad()).isZero();
        assertThat(after.status()).isEqualTo(DelivererStatus.DISPONIBLE);
    }

    @Test
    void statistics_countReturnedAsFailure_notInProgress() {
        StatisticsResponse before = statisticsService.compute(null, null, null, null);

        OrderResponse o = deliveryService.create(order(5.0, 0.1));
        deliveryService.transition(o.id(), OrderStatus.ASSIGNEE);
        deliveryService.transition(o.id(), OrderStatus.PRISE_EN_CHARGE);
        deliveryService.transition(o.id(), OrderStatus.EN_TRANSIT);
        deliveryService.transition(o.id(), OrderStatus.ECHEC_LIVRAISON);
        deliveryService.transition(o.id(), OrderStatus.RETOURNEE);

        StatisticsResponse after = statisticsService.compute(null, null, null, null);
        assertThat(after.failed()).isEqualTo(before.failed() + 1);
        assertThat(after.inProgress()).isEqualTo(before.inProgress());
        assertThat(after.totalOrders()).isEqualTo(before.totalOrders() + 1);
    }

    @Test
    void transition_followsStateMachine() {
        newDeliverer("+261 34 777 77 77", 3, 100.0, 1.0);
        Long id = deliveryService.create(order(5.0, 0.1)).id();

        deliveryService.assign(id);
        deliveryService.transition(id, OrderStatus.PRISE_EN_CHARGE);
        deliveryService.transition(id, OrderStatus.EN_TRANSIT);
        deliveryService.transition(id, OrderStatus.ECHEC_LIVRAISON);
        deliveryService.transition(id, OrderStatus.RETOURNEE);

        assertThat(deliveryService.getById(id).status()).isEqualTo(OrderStatus.RETOURNEE);

        assertThatThrownBy(() -> deliveryService.transition(id, OrderStatus.ANNULEE))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void transition_rejectsIllegalJump() {
        newDeliverer("+261 34 888 88 88", 3, 100.0, 1.0);
        Long id = deliveryService.create(order(5.0, 0.1)).id();
        deliveryService.assign(id);

        assertThatThrownBy(() -> deliveryService.transition(id, OrderStatus.EN_TRANSIT))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void delivererCrud_createUpdateDeactivate() {
        DelivererResponse created = newDeliverer("+261 34 111 11 11", 4, 80.0, 0.8);
        assertThat(created.currentLoad()).isZero();

        DelivererResponse updated = delivererService.update(created.id(),
                new UpdateDelivererRequest("Rina", "Rabary", "+261 34 111 11 11", "Scooter", "Ankorondrano",
                        2, 40.0, 0.25, -18.88, 47.51, 4.8));
        assertThat(updated.vehicle()).isEqualTo("Scooter");
        assertThat(updated.maxCapacity()).isEqualTo(2);

        DelivererResponse disabled = delivererService.setActive(updated.id(), false);
        assertThat(disabled.active()).isFalse();

        DelivererResponse enabled = delivererService.setActive(updated.id(), true);
        assertThat(enabled.active()).isTrue();
    }

    @Test
    void myOrders_scopeToConnectedUser() {
        User client = client();
        User company = company();

        OrderResponse created = deliveryService.create(order(5.0, 0.1), client);

        assertThat(deliveryService.myOrders(client).stream().map(OrderResponse::id))
                .contains(created.id());
        assertThat(deliveryService.myOrders(company))
                .noneMatch(o -> o.id().equals(created.id()));
    }

    @Test
    void rest_createOrder_withColisDetails_linkedToClient() throws Exception {
        User client = client();
        String body = """
                {
                  "client": "%s",
                  "pickupAddress": "Rue A",
                  "deliveryAddress": "Rue B",
                  "weight": 8.0,
                  "distance": 6.0,
                  "volume": 0.3,
                  "description": "Colis fragile",
                  "quantity": 2,
                  "fragile": true,
                  "date": "%s",
                  "time": "14:00:00",
                  "receiver": "Jean"
                }
                """.formatted(client.fullName(), LocalDate.now().plusDays(3));

        mockMvc.perform(post("/api/orders")
                        .with(user(client.email()).roles("CLIENT"))
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.objet").value("Colis fragile"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.fragile").value(true))
                .andExpect(jsonPath("$.clientId").value(client.id()));
    }

    @Test
    void security_clientCanSeeOwnOrders_butNotDeliverersOrStats() throws Exception {
        User client = client();
        mockMvc.perform(get("/api/orders/mine").with(user(client.email()).roles("CLIENT")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/deliverers").with(user(client.email()).roles("CLIENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/statistics").with(user(client.email()).roles("CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void security_adminCanManageDeliverers() throws Exception {
        mockMvc.perform(get("/api/deliverers").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/orders").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void delivererRestTransition_usesDelivererFlow_notStaffTransitions() throws Exception {
        User livreur = userRepository.findByEmail("livreur").orElseThrow();
        Deliverer lucas = delivererRepository.findByUserRefId(livreur.id()).orElseThrow();
        DeliveryOrder order = new DeliveryOrder(null, "CMD-LIV-TEST", "Client X", "Rue A", "Rue B", 1.0, 1.0, 1000.0,
                OrderStatus.ASSIGNEE, lucas.fullName(), null);
        order.setDelivererRef(lucas);
        order.setClientRef(client());
        DeliveryOrder saved = orderRepository.save(order);

        mockMvc.perform(post("/api/orders/" + saved.id() + "/PRISE_EN_CHARGE")
                        .with(user(livreur.email()).roles("LIVREUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRISE_EN_CHARGE"));

        mockMvc.perform(post("/api/orders/" + saved.id() + "/ANNULEE")
                        .with(user(livreur.email()).roles("LIVREUR")))
                .andExpect(status().isUnprocessableEntity());
    }
}