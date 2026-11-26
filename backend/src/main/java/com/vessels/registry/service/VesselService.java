package com.vessels.registry.service;

import com.vessels.registry.domain.Vessel;
import com.vessels.registry.repository.VesselRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VesselService {

    private final VesselRepository vessels;

    public VesselService(VesselRepository vessels) {
        this.vessels = vessels;
    }

    public List<Vessel> findAll() {
        return vessels.findAllByOrderByNameAsc();
    }
}
