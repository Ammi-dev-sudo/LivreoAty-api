package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.TariffSetting;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TariffSettingRepository extends JpaRepository<TariffSetting, Long> {

    Optional<TariffSetting> findFirstByOrderByIdAsc();
}
