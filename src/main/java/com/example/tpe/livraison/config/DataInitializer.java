package com.example.tpe.livraison.config;

import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import com.example.tpe.livraison.entity.DeliveryOrder;
import com.example.tpe.livraison.entity.DeliveryProof;
import com.example.tpe.livraison.entity.Incident;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.OrderStatus;
import com.example.tpe.livraison.entity.Package;
import com.example.tpe.livraison.entity.TrackingEvent;
import com.example.tpe.livraison.entity.User;
import com.example.tpe.livraison.entity.UserRole;
import com.example.tpe.livraison.entity.UserType;
import com.example.tpe.livraison.repository.DelivererRepository;
import com.example.tpe.livraison.repository.IncidentRepository;
import com.example.tpe.livraison.repository.OrderRepository;
import com.example.tpe.livraison.repository.TariffSettingRepository;
import com.example.tpe.livraison.repository.TrackingEventRepository;
import com.example.tpe.livraison.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final String DEMO_MARKER = "CMD-FD-0001";

    private final UserRepository userRepository;
    private final DelivererRepository delivererRepository;
    private final OrderRepository orderRepository;
    private final TrackingEventRepository trackingEventRepository;
    private final IncidentRepository incidentRepository;
    private final TariffSettingRepository tariffSettingRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, DelivererRepository delivererRepository,
            OrderRepository orderRepository, TrackingEventRepository trackingEventRepository,
            IncidentRepository incidentRepository, TariffSettingRepository tariffSettingRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.delivererRepository = delivererRepository;
        this.orderRepository = orderRepository;
        this.trackingEventRepository = trackingEventRepository;
        this.incidentRepository = incidentRepository;
        this.tariffSettingRepository = tariffSettingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureAccounts();
        ensureDemoAccounts();
        ensureTariff();
        if (delivererRepository.count() == 0) {
            seedAntananarivoNetwork();
        }
        ensureFleet();
        linkDeliverers();
        seedDemoOrders();
    }

    private void seedAntananarivoNetwork() {
        Deliverer lucas = deliverer("Lucas", "Martin", "+261 34 12 456 78", "Vélo cargo", "Analakely",
                -18.9085, 47.5255, 4.9);
        Deliverer sarah = deliverer("Sarah", "Moreau", "+261 34 81 090 11", "Scooter", "Ankorondrano",
                -18.8790, 47.5140, 4.8);
        Deliverer nicolas = deliverer("Nicolas", "Bernard", "+261 32 21 640 02", "Utilitaire", "Isoraka",
                -18.9030, 47.5205, 4.7);
        Deliverer julie = deliverer("Julie", "Robert", "+261 33 43 210 09", "Vélo cargo", "Ambohipo",
                -18.9250, 47.5150, 4.6);

        User marie = userRepository.findByEmail("client1").orElse(null);
        User florence = userRepository.findByEmail("client2").orElse(null);
        User atelier = userRepository.findByEmail("entreprise1").orElse(null);
        User librairie = userRepository.findByEmail("entreprise2").orElse(null);

        mission("CMD-TANA-01", "Colis express", lucas, marie, atelier,
                "Analakely, Antananarivo 101", "Anosy, Antananarivo 101",
                -18.9085, 47.5255, -18.9160, 47.5200, 4500);
        mission("CMD-TANA-02", "Pli administratif", sarah, marie, atelier,
                "Ankorondrano, Antananarivo 101", "Antanimena, Antananarivo 101",
                -18.8790, 47.5140, -18.8910, 47.5170, 3000);
        mission("CMD-TANA-03", "Colis boutique", nicolas, florence, librairie,
                "Isoraka, Antananarivo 101", "67 Ha, Antananarivo 101",
                -18.9030, 47.5205, -18.9055, 47.5200, 3500);
        mission("CMD-TANA-04", "Marchandise", julie, florence, librairie,
                "Ambohipo, Antananarivo 101", "Ambohijatovo, Antananarivo 101",
                -18.9250, 47.5150, -18.9088, 47.5230, 5000);

        request("CMD-TANA-05", "Coffret cadeau", marie, atelier,
                "Analakely, Antananarivo 101", "Ivato, Antananarivo 105",
                -18.9085, 47.5255, -18.7969, 47.4788, 8000);
        request("CMD-TANA-06", "Documents", florence, librairie,
                "Tsaralalana, Antananarivo 101", "Ankorondrano, Antananarivo 101",
                -18.9060, 47.5230, -18.8790, 47.5140, 2500);
    }

    private Deliverer deliverer(String firstName, String lastName, String phone, String vehicle, String zone,
            double lat, double lng, double rating) {
        Deliverer d = new Deliverer(null, firstName, lastName, phone, vehicle, zone, DelivererStatus.EN_LIVRAISON,
                8, 1, rating, true);
        d.setCoordinates(lat, lng);
        d.setMaxWeightKg("Utilitaire".equals(vehicle) ? 500.0 : "Scooter".equals(vehicle) ? 40.0 : 60.0);
        d.setMaxVolumeM3("Utilitaire".equals(vehicle) ? 2.0 : "Scooter".equals(vehicle) ? 0.25 : 0.4);
        return delivererRepository.save(d);
    }

    private void mission(String number, String objet, Deliverer deliverer, User client, User entreprise,
            String pickup, String delivery, double pLat, double pLng, double dLat, double dLng, double price) {
        DeliveryOrder o = new DeliveryOrder(null, number, client != null ? client.fullName() : "Client",
                pickup, delivery, 2.0, 4.0, price, OrderStatus.EN_TRANSIT, deliverer.fullName(), null);
        o.setClientRef(client);
        o.setEntrepriseRef(entreprise);
        o.setDelivererRef(deliverer);
        o.setObjet(objet);
        o.setZone(deliverer.zone());
        o.setPriority(OrderPriority.NORMALE);
        o.setVolume(1.0);
        o.setPickupCoordinates(pLat, pLng);
        o.setDeliveryCoordinates(dLat, dLng);
        o.setPickupDateTime(LocalDateTime.now().minusMinutes(25));
        o.setDeliveryDateTime(LocalDateTime.now().plusMinutes(35));
        o.setExpectedDate(LocalDate.now());
        orderRepository.save(o);
        trackingEventRepository.save(new TrackingEvent(o, OrderStatus.ASSIGNEE, OrderStatus.PRISE_EN_CHARGE,
                "Colis récupéré au point d'enlèvement (" + deliverer.fullName() + ")"));
        trackingEventRepository.save(new TrackingEvent(o, OrderStatus.PRISE_EN_CHARGE, OrderStatus.EN_TRANSIT,
                "En route vers " + delivery + " (" + deliverer.fullName() + ")"));
    }

    private void request(String number, String objet, User client, User entreprise,
            String pickup, String delivery, double pLat, double pLng, double dLat, double dLng, double price) {
        DeliveryOrder o = new DeliveryOrder(null, number, client != null ? client.fullName() : "Client",
                pickup, delivery, 2.0, 4.0, price, OrderStatus.EN_ATTENTE, null, null);
        o.setClientRef(client);
        o.setEntrepriseRef(entreprise);
        o.setObjet(objet);
        o.setPriority(OrderPriority.NORMALE);
        o.setVolume(1.0);
        o.setPickupCoordinates(pLat, pLng);
        o.setDeliveryCoordinates(dLat, dLng);
        o.setPickupDateTime(LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0));
        o.setDeliveryDateTime(LocalDateTime.now().plusDays(1).withHour(14).withMinute(0).withSecond(0).withNano(0));
        o.setExpectedDate(LocalDate.now().plusDays(1));
        orderRepository.save(o);
    }

    private void ensureAccounts() {
        seedAccount("admin", "admin", UserRole.ADMIN, "Admin", "Système", null, "+261 34 00 00 00 01");
        seedAccount("manager", "manager", UserRole.MANAGER, "Miora", "Rakoto", null, "+261 34 00 00 00 08");
        seedAccount("operator", "operator", UserRole.OPERATOR, "Opérateur", "Système", null, "+261 34 00 00 00 02");
        seedAccount("user", "user", UserRole.USER, "Utilisateur", "Système", null, "+261 34 00 00 00 03");
        seedAccount("client1", "client1", UserRole.CLIENT, "Marie", "Petit", null, "+261 34 00 00 00 11");
        seedAccount("client2", "client2", UserRole.CLIENT, "Florence", "Gauthier", null, "+261 34 00 00 00 12");
        seedAccount("entreprise1", "entreprise1", UserRole.ENTREPRISE, "Nina", "Fontaine", "Atelier Solaire",
                "+261 34 00 00 00 21");
        seedAccount("entreprise2", "entreprise2", UserRole.ENTREPRISE, "Arthur", "Lemoine", "Librairie du Nord",
                "+261 34 00 00 00 22");
        seedAccount("livreur", "livreur", UserRole.LIVREUR, "Lucas", "Martin", null, "+261 34 00 00 00 04");
        seedAccount("livreur2", "livreur2", UserRole.LIVREUR, "Sarah", "Moreau", null, "+261 34 00 00 00 05");
        seedAccount("livreur3", "livreur3", UserRole.LIVREUR, "Nicolas", "Bernard", null, "+261 34 00 00 00 06");
        seedAccount("livreur4", "livreur4", UserRole.LIVREUR, "Julie", "Robert", null, "+261 34 00 00 00 07");
    }

    /**
     * Comptes supplémentaires pour rendre les statistiques (clients, livreurs,
     * entreprises) réalistes dans les interfaces de démonstration.
     */
    private void ensureDemoAccounts() {
        String[] firstNames = { "Miora", "Toky", "Fanja", "Hery", "Nadia", "Lova", "Mamy", "Soa", "Tiana",
                "Fara", "Lina", "Rado", "Vero", "Haja", "Naina", "Tahina", "Miora", "Andry", "Sitraka", "Fenosoa",
                "Rina", "Tojo", "Lalao", "Zo" };
        String[] lastNames = { "Rakoto", "Andria", "Ranaivo", "Rabe", "Randria", "Razafy", "Rasoanaivo",
                "Ramanana", "Raveloson", "Ratsimba", "Andrianina", "Raharison", "Rajaona", "Rakotondrabe",
                "Razafindrakoto", "Rakotomalala", "Razafimahatratra", "Andriamihaja", "Rafanomezantsoa", "Rabemananjara",
                "Rasoarimalala", "Rakotonirina", "Randrianasolo", "Razafinjoelina" };
        for (int i = 0; i < 24; i++) {
            int index = i + 3;
            String email = "client" + index;
            seedAccount(email, email, UserRole.CLIENT, firstNames[i], lastNames[i], null,
                    String.format("+261 34 10 %02d %02d", (index / 10) % 100, index % 100));
        }
        String[] companies = { "Boutique Baobab", "Tech Antananarivo", "Épicerie du Marché", "Studio Manga",
                "Pharmacie Centrale", "Maison Tanana" };
        for (int i = 0; i < companies.length; i++) {
            int index = i + 3;
            String email = "entreprise" + index;
            seedAccount(email, email, UserRole.ENTREPRISE, firstNames[i], lastNames[i + 5], companies[i],
                    String.format("+261 34 20 %02d %02d", (index / 10) % 100, index % 100));
        }
        String[] livreurFirst = { "Faly", "Solo", "Rivo", "Nantenaina", "Tsiry", "Manda", "Feno", "Herizo",
                "Aina", "Mickael", "Yann", "Nirina", "Rija", "Tovo" };
        String[] livreurLast = { "Rakoto", "Andria", "Ranaivo", "Rabe", "Randria", "Razafy", "Rasoanaivo",
                "Ramanana", "Raveloson", "Ratsimba", "Andrianina", "Raharison", "Rajaona", "Rakotondrabe" };
        for (int i = 0; i < livreurFirst.length; i++) {
            int index = i + 5;
            String email = "livreur" + index;
            seedAccount(email, email, UserRole.LIVREUR, livreurFirst[i], livreurLast[i], null,
                    String.format("+261 34 30 %02d %02d", (index / 10) % 100, index % 100));
        }
    }

    private void seedAccount(String email, String rawPassword, UserRole role, String firstName, String lastName,
            String company, String phone) {
        if (userRepository.existsByEmail(email)) {
            return;
        }
        UserType userType = role == UserRole.ENTREPRISE ? UserType.ENTREPRISE : UserType.PARTICULIER;
        userRepository.save(new User(null, firstName, lastName, email, phone, company, userType, true,
                LocalDateTime.now(), passwordEncoder.encode(rawPassword), role));
    }

    private void ensureFleet() {
        String[][] fleet = {
                { "Faly", "Rakoto", "Moto", "Analakely" },
                { "Solo", "Andria", "Scooter", "Ankorondrano" },
                { "Rivo", "Ranaivo", "Vélo cargo", "Isoraka" },
                { "Nantenaina", "Rabe", "Moto", "Andraharo" },
                { "Tsiry", "Randria", "Voiture", "Ivandry" },
                { "Manda", "Razafy", "Scooter", "Anosy" },
                { "Feno", "Rasoanaivo", "Moto", "67 Ha" },
                { "Herizo", "Ramanana", "Vélo cargo", "Ambohipo" },
                { "Aina", "Raveloson", "Moto", "Ambohibao" },
                { "Mickael", "Ratsimba", "Voiture", "Analakely" },
                { "Yann", "Andrianina", "Scooter", "Ankorondrano" },
                { "Nirina", "Raharison", "Moto", "Isoraka" },
                { "Rija", "Rajaona", "Vélo cargo", "Andraharo" },
                { "Tovo", "Rakotondrabe", "Moto", "Ivandry" },
        };
        DelivererStatus[] statuses = { DelivererStatus.DISPONIBLE, DelivererStatus.EN_LIVRAISON,
                DelivererStatus.DISPONIBLE, DelivererStatus.PAUSE, DelivererStatus.DISPONIBLE,
                DelivererStatus.EN_LIVRAISON };
        for (int i = 0; i < fleet.length; i++) {
            String phone = String.format("+261 34 40 %02d %02d", (i + 1) / 10, (i + 1) % 100);
            if (delivererRepository.existsByPhone(phone)) {
                continue;
            }
            Deliverer d = new Deliverer(null, fleet[i][0], fleet[i][1], phone, fleet[i][2], fleet[i][3],
                    statuses[i % statuses.length], 8, i % 4, 4.2 + (i % 8) / 10.0, true);
            d.setCoordinates(-18.91 + (i % 5) * 0.009, 47.52 + (i % 6) * 0.011);
            d.setMaxWeightKg("Voiture".equals(fleet[i][2]) ? 500.0 : "Scooter".equals(fleet[i][2]) ? 40.0 : 60.0);
            d.setMaxVolumeM3("Voiture".equals(fleet[i][2]) ? 2.0 : 0.4);
            delivererRepository.save(d);
        }
    }

    /**
     * Jeu de données de démonstration : 180 commandes réparties sur les six derniers
     * mois, avec des statuts variés, des preuves de livraison et des incidents.
     */
    private void seedDemoOrders() {
        if (orderRepository.existsByNumber(DEMO_MARKER)) {
            return;
        }
        Random random = new Random(20260416L);
        List<User> clients = new ArrayList<>(userRepository.findByRoleAndActiveTrue(UserRole.CLIENT));
        clients.addAll(userRepository.findByRoleAndActiveTrue(UserRole.ENTREPRISE));
        List<Deliverer> deliverers = delivererRepository.findByActiveTrueOrderByLastNameAsc();
        if (clients.isEmpty() || deliverers.isEmpty()) {
            return;
        }

        String[] zones = { "Analakely", "Ankorondrano", "Andraharo", "Ambohibao", "Ivandry", "Isoraka",
                "Anosy", "67 Ha", "Ambohipo", "Antanimena" };
        String[] streets = { "Avenue de l'Indépendance", "Route des hydrocarbures",
                "Rue Rainandriamampandry", "Lot II M 45", "Boulevard de l'Europe",
                "Rue Ravoninahitriniarivo", "Rue Amiral Didier", "Rue Andrianary Ratianarivo" };
        String[] objects = { "Burger Deluxe", "Pizza Italienne", "Coca-Cola", "Eau Minérale", "Documents urgents",
                "Colis fragile", "Commande boutique", "Pièces détachées", "Dossier administratif",
                "Équipement informatique", "Produits frais", "Fleurs fraîches", "Casque audio", "Lampe de bureau" };
        String[] receivers = { "Andry R.", "Vola M.", "Tahiry N.", "Noro R.", "Koto A.", "Fanja T.", "Hery S.",
                "Lova H.", "Mamy R.", "Soa A." };
        OrderPriority[] priorities = { OrderPriority.FAIBLE, OrderPriority.NORMALE, OrderPriority.NORMALE,
                OrderPriority.NORMALE, OrderPriority.URGENTE };
        IncidentType[] incidentTypes = IncidentType.values();

        int incidentsCreated = 0;
        LocalDateTime now = LocalDateTime.now();

        for (int i = 1; i <= 180; i++) {
            User client = clients.get(random.nextInt(clients.size()));
            User company = client.userType() == UserType.ENTREPRISE ? client : null;
            Deliverer deliverer = deliverers.get(random.nextInt(deliverers.size()));
            String zone = zones[random.nextInt(zones.length)];
            String pickup = streets[random.nextInt(streets.length)] + ", " + zone + ", Antananarivo";
            String delivery = streets[random.nextInt(streets.length)] + ", "
                    + zones[random.nextInt(zones.length)] + ", Antananarivo";
            double weight = Math.round((0.5 + random.nextDouble() * 14.0) * 10) / 10.0;
            double volume = Math.round((0.02 + random.nextDouble() * 0.8) * 1000) / 1000.0;
            double distance = Math.round((1.2 + random.nextDouble() * 17.0) * 10) / 10.0;
            OrderPriority priority = priorities[random.nextInt(priorities.length)];
            double price = Math.round(2000 + distance * 750 + weight * 250 + volume * 1000
                    + (priority == OrderPriority.URGENTE ? 1500 : 0));

            int roll = random.nextInt(100);
            OrderStatus status;
            if (roll < 62) {
                status = OrderStatus.LIVREE;
            } else if (roll < 70) {
                status = OrderStatus.EN_TRANSIT;
            } else if (roll < 76) {
                status = OrderStatus.ASSIGNEE;
            } else if (roll < 81) {
                status = OrderStatus.PRISE_EN_CHARGE;
            } else if (roll < 86) {
                status = OrderStatus.EN_ATTENTE;
            } else if (roll < 90) {
                status = OrderStatus.CREEE;
            } else if (roll < 94) {
                status = OrderStatus.ECHEC_LIVRAISON;
            } else if (roll < 97) {
                status = OrderStatus.RETOURNEE;
            } else {
                status = OrderStatus.ANNULEE;
            }

            LocalDateTime createdAt = now.minusDays(random.nextInt(175)).minusHours(random.nextInt(20))
                    .minusMinutes(random.nextInt(60));
            String number = String.format("CMD-FD-%04d", i);
            String receiver = receivers[random.nextInt(receivers.length)];

            DeliveryOrder o = new DeliveryOrder(null, number, client.fullName(), pickup, delivery, weight,
                    distance, price, status, null, receiver);
            o.setClientRef(client);
            o.setEntrepriseRef(company);
            if (status != OrderStatus.EN_ATTENTE && status != OrderStatus.CREEE) {
                o.setDelivererRef(deliverer);
            }
            o.setObjet(objects[random.nextInt(objects.length)]);
            o.setZone(zone);
            o.setPriority(priority);
            o.setVolume(volume);
            o.setColis(new Package(null, o.objet(), weight, volume, 1 + random.nextInt(3), random.nextInt(7) == 0));
            o.setPickupCoordinates(-18.91 + random.nextDouble() * 0.05, 47.50 + random.nextDouble() * 0.06);
            o.setDeliveryCoordinates(-18.91 + random.nextDouble() * 0.05, 47.50 + random.nextDouble() * 0.06);
            o.setExpectedDate(createdAt.toLocalDate());
            o.setPickupDateTime(createdAt.plusHours(2));
            o.setDeliveryDateTime(createdAt.plusHours(5));
            o.setCreatedAt(createdAt);
            o.setConfirmationCode(String.format("FD%06d", i));

            LocalDateTime proofDate = createdAt.plusHours(1).plusMinutes(20 + random.nextInt(150));
            if (status == OrderStatus.LIVREE) {
                o.markDeparted(createdAt.plusMinutes(30 + random.nextInt(40)));
                o.markArrived(proofDate);
                o.addTraveledDistance(distance * 1.05);
                o.withProof(new DeliveryProof(null, receiver, String.format("P%06d", i), proofDate,
                        "Livraison confirmée par " + receiver));
                o.setClosedAt(proofDate);
            } else if (status == OrderStatus.EN_TRANSIT || status == OrderStatus.PRISE_EN_CHARGE) {
                o.markDeparted(createdAt.plusMinutes(30 + random.nextInt(60)));
            } else if (status == OrderStatus.ECHEC_LIVRAISON || status == OrderStatus.RETOURNEE
                    || status == OrderStatus.ANNULEE) {
                o.setClosedAt(createdAt.plusDays(1));
            }

            orderRepository.save(o);

            LocalDateTime step = createdAt.plusMinutes(20);
            if (status != OrderStatus.CREEE && status != OrderStatus.EN_ATTENTE) {
                TrackingEvent assigned = new TrackingEvent(o, OrderStatus.CREEE, OrderStatus.ASSIGNEE,
                        "Commande affectée à " + deliverer.fullName());
                assigned.setHappenedAt(step);
                trackingEventRepository.save(assigned);
                step = step.plusMinutes(15);
            }
            if (status == OrderStatus.PRISE_EN_CHARGE || status == OrderStatus.EN_TRANSIT
                    || status == OrderStatus.LIVREE || status == OrderStatus.ECHEC_LIVRAISON
                    || status == OrderStatus.RETOURNEE) {
                TrackingEvent pickupEvent = new TrackingEvent(o, OrderStatus.ASSIGNEE, OrderStatus.PRISE_EN_CHARGE,
                        "Colis récupéré au point d'enlèvement");
                pickupEvent.setHappenedAt(step);
                trackingEventRepository.save(pickupEvent);
                step = step.plusMinutes(20);
            }
            if (status == OrderStatus.EN_TRANSIT || status == OrderStatus.LIVREE
                    || status == OrderStatus.ECHEC_LIVRAISON || status == OrderStatus.RETOURNEE) {
                TrackingEvent transit = new TrackingEvent(o, OrderStatus.PRISE_EN_CHARGE, OrderStatus.EN_TRANSIT,
                        "En route vers " + delivery);
                transit.setHappenedAt(step);
                trackingEventRepository.save(transit);
            }
            if (status == OrderStatus.LIVREE) {
                TrackingEvent done = new TrackingEvent(o, OrderStatus.EN_TRANSIT, OrderStatus.LIVREE,
                        "Colis remis à " + receiver);
                done.setHappenedAt(proofDate);
                trackingEventRepository.save(done);
            } else if (status == OrderStatus.ECHEC_LIVRAISON || status == OrderStatus.RETOURNEE
                    || status == OrderStatus.ANNULEE) {
                TrackingEvent closed = new TrackingEvent(o, OrderStatus.EN_TRANSIT, status,
                        "Commande clôturée : " + status.name().toLowerCase().replace('_', ' '));
                closed.setHappenedAt(createdAt.plusDays(1));
                trackingEventRepository.save(closed);
            }

            if (incidentsCreated < 26 && (status == OrderStatus.LIVREE || status == OrderStatus.ECHEC_LIVRAISON
                    || status == OrderStatus.RETOURNEE) && random.nextInt(7) == 0) {
                IncidentType type = incidentTypes[random.nextInt(incidentTypes.length)];
                IncidentPriority incidentPriority = random.nextInt(6) == 0 ? IncidentPriority.URGENTE
                        : IncidentPriority.NORMALE;
                IncidentStatus incidentStatus = random.nextInt(3) == 0 ? IncidentStatus.OUVERT
                        : random.nextInt(2) == 0 ? IncidentStatus.EN_COURS : IncidentStatus.RESOLU;
                Incident incident = new Incident(null, type, incidentPriority, incidentStatus,
                        "Signalement de démonstration pour la commande " + number + ".",
                        createdAt.plusMinutes(45 + random.nextInt(60)));
                incident.setOrder(o);
                incident.setDeliverer(deliverer);
                incidentRepository.save(incident);
                incidentsCreated++;
            }
        }
    }

    private void linkDeliverers() {
        for (Deliverer d : delivererRepository.findAll()) {
            if (d.userRef() != null) {
                continue;
            }
            userRepository.findByRoleAndActiveTrue(UserRole.LIVREUR).stream()
                    .filter(u -> u.firstName().equalsIgnoreCase(d.firstName()))
                    .findFirst().ifPresent(u -> {
                        d.setUserRef(u);
                        delivererRepository.save(d);
                    });
        }
    }

    private void ensureTariff() {
        if (tariffSettingRepository.findFirstByOrderByIdAsc().isEmpty()) {
            tariffSettingRepository.save(new com.example.tpe.livraison.entity.TariffSetting());
        }
    }
}
