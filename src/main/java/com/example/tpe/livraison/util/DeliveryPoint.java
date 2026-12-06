package com.example.tpe.livraison.util;

import java.util.List;

public record DeliveryPoint(String label, String address, double lat, double lng) {

    public static final List<DeliveryPoint> ALL = List.of(
            new DeliveryPoint("Antananarivo", "Antananarivo, Madagascar", -18.8792, 47.5079),
            new DeliveryPoint("Antsirabe", "Antsirabe, Madagascar", -19.8659, 47.0333),
            new DeliveryPoint("Toamasina", "Toamasina, Madagascar", -18.1499, 49.4023),
            new DeliveryPoint("Fianarantsoa", "Fianarantsoa, Madagascar", -21.4527, 47.0857),
            new DeliveryPoint("Mahajanga", "Mahajanga, Madagascar", -15.7167, 46.3167),
            new DeliveryPoint("Toliara", "Toliara, Madagascar", -23.3568, 43.6667),
            new DeliveryPoint("Antsiranana", "Antsiranana, Madagascar", -12.2795, 49.2913));
}
