package com.godavariskitchen.repository;

import com.godavariskitchen.entity.SystemSetting;
import com.godavariskitchen.enums.SystemSettingCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, Long> {
    Optional<SystemSetting> findBySettingKeyIgnoreCase(String settingKey);
    List<SystemSetting> findByCategory(SystemSettingCategory category);
}