package dev.dipak.feedback.repo;

import dev.dipak.feedback.domain.Business;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessRepository extends JpaRepository<Business, Long> {}
