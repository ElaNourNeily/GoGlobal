# Projet de démonstration — API REST Spring Boot
Profil fictif : Amina Demo · SkillForge

Objectif : créer un endpoint qui expose un catalogue de livres et retourne un DTO JSON.

```java
@RestController
@RequestMapping("/api/books")
class BookController {
    @GetMapping
    List<BookDto> list() {
        return List.of(new BookDto(1L, "Clean architecture"));
    }
}
record BookDto(Long id, String title) {}
```

Critères de validation : GET /api/books retourne 200, un tableau JSON et des champs
id et title. Un scénario de test vérifie la forme de la réponse avec MockMvc.

Ce document est un artefact pédagogique fictif pour la démonstration SkillForge.

