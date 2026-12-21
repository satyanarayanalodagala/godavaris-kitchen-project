package com.godavariskitchen.repository;

import com.godavariskitchen.entity.SystemBackup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SystemBackupRepository extends JpaRepository<SystemBackup, Long> {
    List<SystemBackup> findAllByOrderByCreatedAtDesc();
}