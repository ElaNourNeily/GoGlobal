# Keycloak avec le realm SkillForge déjà intégré à l'image :
# l'image se pousse sur Docker Hub et démarre telle quelle dans le cloud (cours Atelier 2).
FROM quay.io/keycloak/keycloak:26.8.2
COPY skillforge-realm.json /opt/keycloak/data/import/SkillForge-realm.json
ENV KC_BOOTSTRAP_ADMIN_USERNAME=admin \
    KC_BOOTSTRAP_ADMIN_PASSWORD=admin
ENTRYPOINT ["/opt/keycloak/bin/kc.sh"]
CMD ["start-dev", "--import-realm"]
