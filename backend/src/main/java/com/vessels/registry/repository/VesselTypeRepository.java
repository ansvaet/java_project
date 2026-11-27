package com.vessels.registry.repository;

import com.vessels.registry.domain.VesselType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VesselTypeRepository extends JpaRepository<VesselType, Long> {

    List<VesselType> findAllByOrderByNameAsc();

    Optional<VesselType> findByCode(String code);
}
