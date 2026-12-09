package tn.esprit.skillforge.catalogue.web;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;

/** Accès aux rôles de l'appelant (rôles Keycloak convertis en autorités ROLE_xxx). */
public final class CurrentUser {

    /** Rôles autorisés à écrire dans le catalogue et à voir les brouillons. */
    private static final Set<String> EDITEURS = Set.of("ROLE_TEACHER", "ROLE_ADMIN");

    private CurrentUser() { }

    /** Enseignants (et admins) voient aussi les formations en brouillon ou archivées. */
    public static boolean voitLesBrouillons() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (EDITEURS.contains(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
