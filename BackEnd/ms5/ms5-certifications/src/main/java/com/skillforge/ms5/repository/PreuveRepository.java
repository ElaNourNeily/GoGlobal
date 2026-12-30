package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.Preuve;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PreuveRepository extends JpaRepository<Preuve,UUID>{ List<Preuve> findAllByRealisationId(UUID realisationId); long countByRealisationPortfolioId(UUID portfolioId); long countByRealisationPortfolioIdAndRealisationBrouillonFalse(UUID portfolioId); }
