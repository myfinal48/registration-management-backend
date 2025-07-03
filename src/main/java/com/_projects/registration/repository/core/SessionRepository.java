package com._projects.registration.repository.core;

import com._projects.registration.model.core.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {
    Optional<Session> findByIsActiveTrue();
    boolean existsByName(String name);
}