package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.Portfolio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PortfolioRepository extends JpaRepository<Portfolio,UUID>{ List<Portfolio> findAllByPublieTrueAndVisibilite(com.skillforge.ms5.domain.Types.Visibilite visibilite); List<Portfolio> findAllByUserId(UUID userId); Optional<Portfolio> findByIdAndUserId(UUID id,UUID userId); }
