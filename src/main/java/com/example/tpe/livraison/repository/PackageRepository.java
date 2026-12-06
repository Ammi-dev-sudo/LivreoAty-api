package com.example.tpe.livraison.repository;

import com.example.tpe.livraison.entity.Package;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PackageRepository extends JpaRepository<Package, Long> {
}