package com.vessels.registry.repository;

import com.vessels.registry.domain.Port;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortRepository extends JpaRepository<Port, Long> {

    List<Port> findAllByOrderByNameAsc();

    boolean existsByUnlocode(String unlocode);

    boolean existsByUnlocodeAndIdNot(String unlocode, Long id);
}
