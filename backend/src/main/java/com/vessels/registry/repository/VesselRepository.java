package com.vessels.registry.repository;

import com.vessels.registry.domain.Vessel;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VesselRepository extends JpaRepository<Vessel, Long> {

    @EntityGraph(attributePaths = {"type", "owner", "homePort"})
    List<Vessel> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = {"type", "owner", "homePort"})
    Optional<Vessel> findWithDetailsById(Long id);

    List<Vessel> findAllByImoIn(Collection<String> imos);

    boolean existsByImo(String imo);

    boolean existsByMmsi(String mmsi);

    boolean existsByOwnerId(Long ownerId);

    boolean existsByHomePortId(Long portId);

    boolean existsByImoAndIdNot(String imo, Long id);

    boolean existsByMmsiAndIdNot(String mmsi, Long id);
}
