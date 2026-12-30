package tn.esprit.ateliers.web;

import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class PageSort {
    private PageSort() {}

    static Pageable validate(Pageable page, String... allowedProperties) {
        Set<String> allowed = Set.of(allowedProperties);
        for (var order : page.getSort()) {
            if (!allowed.contains(order.getProperty())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Champ de tri invalide: " + order.getProperty());
            }
        }
        return page;
    }
}
