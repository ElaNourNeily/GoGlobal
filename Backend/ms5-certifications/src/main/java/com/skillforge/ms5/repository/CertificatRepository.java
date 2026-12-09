package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.Certificat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CertificatRepository extends JpaRepository<Certificat,UUID>{ Optional<Certificat> findByCode(String code); boolean existsByPortfolioIdAndTypeCertification(UUID portfolioId,String type); long countByPortfolioId(UUID portfolioId); }
