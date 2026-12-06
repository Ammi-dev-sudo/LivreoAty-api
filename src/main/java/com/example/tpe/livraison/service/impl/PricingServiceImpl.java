package com.example.tpe.livraison.service.impl;

import com.example.tpe.livraison.dto.request.TariffRequest;
import com.example.tpe.livraison.entity.OrderPriority;
import com.example.tpe.livraison.entity.TariffSetting;
import com.example.tpe.livraison.exception.BusinessException;
import com.example.tpe.livraison.repository.TariffSettingRepository;
import com.example.tpe.livraison.service.PricingService;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PricingServiceImpl implements PricingService {

    private final TariffSettingRepository repository;

    public PricingServiceImpl(TariffSettingRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public TariffSetting current() {
        return repository.findFirstByOrderByIdAsc().orElseGet(() -> repository.save(new TariffSetting()));
    }

    @Override
    @Transactional
    public TariffSetting update(TariffRequest r) {
        if (r.urgentMultiplier() < 1.0) {
            throw new BusinessException("Le multiplicateur d'urgence doit être au moins égal à 1");
        }
        TariffSetting setting = current();
        setting.setBaseFare(r.baseFare());
        setting.setPricePerKm(r.pricePerKm());
        setting.setPricePerKg(r.pricePerKg());
        setting.setPricePerVolume(r.pricePerVolume());
        setting.setUrgentMultiplier(r.urgentMultiplier());
        if (r.roadFactor() != null) {
            setting.setRoadFactor(r.roadFactor());
        }
        validateZoneSurcharges(r.zoneSurcharges());
        setting.setZoneSurchargePercent(r.zoneSurchargePercent());
        setting.setZoneSurcharges(r.zoneSurcharges());
        setting.touch();
        return repository.save(setting);
    }

    private void validateZoneSurcharges(Map<String, Double> grid) {
        if (grid == null) {
            return;
        }
        for (Map.Entry<String, Double> entry : grid.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank()) {
                throw new BusinessException("Chaque zone de la grille doit avoir un nom.");
            }
            if (entry.getValue() == null || entry.getValue() < 0) {
                throw new BusinessException(
                        "La majoration de la zone '" + entry.getKey() + "' doit etre positive.");
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public double estimate(double distanceKm, double weightKg, double volumeM3, OrderPriority priority, String zone) {
        TariffSetting t = current();
        double amount = t.baseFare()
                + distanceKm * t.pricePerKm()
                + weightKg * t.pricePerKg()
                + volumeM3 * t.pricePerVolume();
        if (priority == OrderPriority.URGENTE) {
            amount *= t.urgentMultiplier();
        }
        double zonePercent = t.zoneSurchargePercentFor(zone);
        if (zonePercent > 0) {
            amount *= 1 + zonePercent / 100.0;
        }
        return Math.round(amount / 100.0) * 100.0;
    }
}
