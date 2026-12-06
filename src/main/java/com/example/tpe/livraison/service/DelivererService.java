package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.request.CreateDelivererRequest;
import com.example.tpe.livraison.dto.request.UpdateDelivererRequest;
import com.example.tpe.livraison.dto.response.DelivererResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.DelivererStatus;
import java.util.List;

public interface DelivererService {

    DelivererResponse getById(Long id);

    DelivererResponse create(CreateDelivererRequest request);

    DelivererResponse update(Long id, UpdateDelivererRequest request);

    DelivererResponse setActive(Long id, boolean active);

    List<DelivererResponse> available();

    List<DelivererResponse> all();

    PageResponse<DelivererResponse> search(String search, DelivererStatus status, String zone, Boolean active,
            int page, int size, String sortBy, String sortDir);

    long countActive();

    long countByStatus(DelivererStatus status);

    Deliverer findEntityByUserId(Long userId);

    Deliverer findByUserEmail(String email);
}
