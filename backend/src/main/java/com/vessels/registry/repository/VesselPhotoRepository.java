package com.vessels.registry.repository;

import com.vessels.registry.domain.VesselPhoto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VesselPhotoRepository extends JpaRepository<VesselPhoto, Long> {

    List<VesselPhoto> findAllByVesselIdOrderByUploadedAtDesc(Long vesselId);

    Optional<VesselPhoto> findByIdAndVesselId(Long id, Long vesselId);
}
