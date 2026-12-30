package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.Realisation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RealisationRepository extends JpaRepository<Realisation,UUID>{ List<Realisation> findAllByPortfolioId(UUID portfolioId); long countByPortfolioId(UUID portfolioId); }
