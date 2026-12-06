package com.example.tpe.livraison.service;

import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DeliveryOrder;

public interface AssignmentService {

    Deliverer bestDeliverer(DeliveryOrder order);

    boolean canTransport(Deliverer deliverer, DeliveryOrder order);
}
