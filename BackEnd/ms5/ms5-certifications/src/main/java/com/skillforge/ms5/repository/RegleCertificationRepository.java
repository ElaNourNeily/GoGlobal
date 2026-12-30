package com.skillforge.ms5.repository;
import com.skillforge.ms5.domain.RegleCertification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RegleCertificationRepository extends JpaRepository<RegleCertification,UUID>{ java.util.List<RegleCertification> findAllByActiveTrueOrderByTypeCertificationAsc(); Optional<RegleCertification> findFirstByTypeCertificationAndActiveTrueOrderByVersionDesc(String type); Optional<RegleCertification> findFirstByTypeCertificationOrderByVersionDesc(String type); }
