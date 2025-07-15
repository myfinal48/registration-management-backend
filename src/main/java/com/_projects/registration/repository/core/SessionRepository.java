package com._projects.registration.repository.core;

import com._projects.registration.model.core.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, Long id);
    List<Session> findByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate today1, LocalDate today2);
    List<Session> findByYear(String year);
    @Query("SELECT COUNT(s) > 0 FROM Session s WHERE (:id IS NULL OR s.id <> :id) AND s.startDate <= :endDate AND s.endDate >= :startDate")
    boolean existsOverlappingSession(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, @Param("id") Long id);
}