package com.skillforge.ms5.api;

import com.skillforge.ms5.domain.Types;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;

public final class ApiDtos {
  private ApiDtos() {}
  public record PortfolioRequest(@NotNull Types.Visibilite visibilite) {}
  public record PortfolioPatch(@NotNull Types.Visibilite visibilite) {}
  public record PortfolioView(UUID id, UUID userId, Types.Visibilite visibilite, Instant misAJourLe, boolean publie) {}
  public record RealisationRequest(@NotNull UUID portfolioId,@NotBlank @Size(max=200) String sourceRef,@NotNull Types.TypeRealisation type) {}
  public record RealisationPatch(@NotBlank @Size(max=200) String sourceRef,@NotNull Types.TypeRealisation type) {}
  public record RealisationView(UUID id,UUID portfolioId,String sourceRef,Types.TypeRealisation type,boolean brouillon) {}
  public record PreuveRequest(@NotNull UUID realisationId,@NotBlank @Size(max=1000) String lien,@NotBlank @Pattern(regexp="(?i)[0-9a-f]{64}",message="empreinte doit être un SHA-256 hexadécimal") String empreinte) {}
  public record PreuveView(UUID id,UUID realisationId,String empreinte,String lien,Instant creeLe,boolean empreinteFormatValide) {}
  public record EligibiliteRequest(@NotNull UUID portfolioId,@NotBlank @Size(max=80) String typeCertification,@NotNull List<@NotNull UUID> resultatIds) {}
  public record EligibiliteView(boolean eligible,String typeCertification,int versionRegles,List<String> motifs) {}
  public record CertificatView(UUID id,UUID portfolioId,String code,Types.EtatCertificat statut,String typeCertification,int versionRegles,Instant emisLe,Instant revoqueLe) {}
  public record EmissionRequest(@NotNull UUID portfolioId,@NotBlank @Size(max=80) String typeCertification,@NotNull List<@NotNull UUID> resultatIds) {}
  public record RevocationRequest(@NotBlank @Size(max=500) String motif) {}
  public record RegleRequest(@NotBlank @Size(max=80) String typeCertification,@Min(0) int preuvesRequises,@Min(0) int evaluationsRequises,@NotBlank @Size(max=500) String description) {}
  public record RuleView(String typeCertification,int version,int preuvesRequises,int evaluationsRequises,String description) {}
  public record VerificationPublique(String code,boolean valide,Types.EtatCertificat statut,String typeCertification,Instant emisLe) {}
  public record ResultatVerificationResponse(UUID tentativeId, UUID userId, boolean eligible) {}
  public record AssessmentValidated(String eventId, UUID tentativeId, UUID userId) {}
  public record CertificateIssued(String eventId,String eventType,UUID certificateId,UUID userId,String code,Instant dateEmission) {}
  public record ApiError(Instant timestamp,int status,String error,String message,String path) {}
}
