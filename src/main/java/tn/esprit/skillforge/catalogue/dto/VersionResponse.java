package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.FormationVersion;

import java.time.Instant;
import java.util.UUID;

public record VersionResponse(UUID id, int version, String resume, Instant createdAt) {

    public static VersionResponse from(FormationVersion v) {
        return new VersionResponse(v.getId(), v.getVersion(), v.getResume(), v.getCreatedAt());
    }
}
