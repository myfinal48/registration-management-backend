package com._projects.registration.repository.core;

import com._projects.registration.model.core.Appeal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AppealRepository extends JpaRepository<Appeal, Long> {
    List<Appeal> findByApplicationId(Long applicationId);
    List<Appeal> findByApplicationUserId(Long userId);
} 