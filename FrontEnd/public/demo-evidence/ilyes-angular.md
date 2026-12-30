# Projet de démonstration — Catalogue Angular
Profil fictif : Ilyes Demo · SkillForge

Objectif : afficher une liste de produits et un indicateur de chargement à partir
d'un client HTTP Angular.

```typescript
interface Product {
  id: number;
  name: string;
  price: number;
}
const visibleProducts = computed(() =>
  products().filter(p => p.name.toLowerCase().includes(search().toLowerCase()))
);
```

Critères de validation : afficher un état vide, traiter les erreurs HTTP et
maintenir un filtrage réactif sans recharger la page.

Ce document est un artefact pédagogique fictif pour la démonstration SkillForge.

