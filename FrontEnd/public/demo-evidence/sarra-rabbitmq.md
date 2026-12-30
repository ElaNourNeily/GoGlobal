# Projet de démonstration — Routage d'événements RabbitMQ
Profil fictif : Sarra Demo · SkillForge

Objectif : définir un contrat d'événement et une file abonnée à un exchange topic.

```json
{
  "eventType": "TaskCompleted",
  "eventVersion": 1,
  "task": "Validate build",
  "status": "SUCCESS"
}
```

Routage : exchange demo.events, clé task.completed, queue demo.results.
Le consommateur accuse réception après traitement. Le test vérifie qu'un événement
sans binding compatible n'atteint pas la queue.

Ce document est un artefact pédagogique fictif pour la démonstration SkillForge.

