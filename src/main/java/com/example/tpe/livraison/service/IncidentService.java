package com.example.tpe.livraison.service;

import com.example.tpe.livraison.dto.request.CreateIncidentRequest;
import com.example.tpe.livraison.dto.response.IncidentResponse;
import com.example.tpe.livraison.dto.response.PageResponse;
import com.example.tpe.livraison.entity.Deliverer;
import com.example.tpe.livraison.entity.IncidentPriority;
import com.example.tpe.livraison.entity.IncidentStatus;
import com.example.tpe.livraison.entity.IncidentType;
import java.time.LocalDate;
import java.util.List;

public interface IncidentService {

    IncidentResponse create(Long orderId, Deliverer deliverer, CreateIncidentRequest request);

    IncidentResponse resolve(Long incidentId, String resolution);

    List<IncidentResponse> listByOrder(Long orderId);

    List<IncidentResponse> recent();

    PageResponse<IncidentResponse> search(Long orderId, Long delivererId, IncidentStatus status, IncidentType type,
            IncidentPriority priority, LocalDate from, LocalDate to, int page, int size, String sortBy,
            String sortDir);

    long countOpen();
}
