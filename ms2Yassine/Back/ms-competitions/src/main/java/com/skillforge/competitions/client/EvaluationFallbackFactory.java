package com.skillforge.competitions.client;

import com.skillforge.competitions.exceptions.BusinessException;

import feign.FeignException;
import feign.RetryableException;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

import lombok.extern.slf4j.Slf4j;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.TimeoutException;

@Component
@Slf4j
public class EvaluationFallbackFactory
        implements FallbackFactory<EvaluationClient> {

    @Override
    public EvaluationClient create(Throwable cause) {

        return id -> {

            // Circuit Breaker ouvert

            if (contientCause(
                    cause,
                    CallNotPermittedException.class)) {

                log.warn(
                        "Circuit Breaker OPEN : appel MS4 bloque."
                );

                throw new BusinessException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "MS4 est temporairement indisponible. "
                                + "Circuit Breaker ouvert."
                );
            }

            // Timeout

            if (contientCause(cause, TimeoutException.class)
                    || contientCause(
                    cause,
                    SocketTimeoutException.class)
                    || contientCause(
                    cause,
                    HttpTimeoutException.class)) {

                log.warn(
                        "Timeout pendant l'appel vers MS4."
                );

                throw new BusinessException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "MS4 ne repond pas dans le delai autorise."
                );
            }

            // Recherche de l'exception Feign

            Throwable erreur = cause;

            while (erreur != null) {

                if (erreur instanceof FeignException ex) {

                    log.warn(
                            "Fallback MS4. Evaluation : {}, HTTP : {}",
                            id,
                            ex.status()
                    );

                    if (ex.status() == 404) {

                        throw BusinessException.notFound(
                                "Evaluation introuvable : " + id
                        );
                    }

                    if (ex instanceof RetryableException
                            || ex.status() == -1
                            || ex.status() == 503
                            || ex.status() == 429) {

                        throw new BusinessException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Le service MS4 est indisponible."
                        );
                    }

                    if (ex.status() == 504) {

                        throw new BusinessException(
                                HttpStatus.GATEWAY_TIMEOUT,
                                "Delai de reponse de MS4 depasse."
                        );
                    }

                    throw new BusinessException(
                            HttpStatus.BAD_GATEWAY,
                            "Erreur recue depuis MS4."
                    );
                }

                erreur = erreur.getCause();
            }

            // Erreur inattendue

            log.error(
                    "Erreur inattendue pendant l'appel MS4.",
                    cause
            );

            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY,
                    "Impossible de verifier l'evaluation dans MS4."
            );
        };
    }

    private boolean contientCause(
            Throwable cause,
            Class<? extends Throwable> type) {

        Throwable actuelle = cause;

        while (actuelle != null) {

            if (type.isInstance(actuelle)) {
                return true;
            }

            actuelle = actuelle.getCause();
        }

        return false;
    }
}