package com._projects.registration.repository.core;

import com._projects.registration.model.core.Template;
import org.springframework.data.jpa.repository.JpaRepository;

//A modifier
public interface TemplateRepository extends JpaRepository<Template, Integer> {
}
