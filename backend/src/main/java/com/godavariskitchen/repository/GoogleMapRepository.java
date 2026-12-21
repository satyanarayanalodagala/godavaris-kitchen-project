
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.GoogleMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GoogleMapRepository extends JpaRepository<GoogleMap, Long> {

    List<GoogleMap> findByActiveTrue();

}
