---
name: review
description: Relire le code d'un module avant commit et le comparer à la conception et aux exigences du projet.
argument-hint: "[module ou dossier, ex. planning]"
disable-model-invocation: true
context: fork
agent: Explore
background: false
---

# Relecture du module : $ARGUMENTS

Tu relis en **lecture seule**. Ne modifie aucun fichier.

1. Repère les fichiers du module `$ARGUMENTS` (back-end, front-end, service-ia selon le cas).
2. Compare-les à :
   - `.claude/skills/spring-module/reference.md` (modèle de domaine : noms, attributs, relations, cardinalités) ;
   - `CLAUDE.md` (règles non négociables) ;
   - la section utile de `docs/Cahier_de_conception_MVP.md` (exigences EF et ENF du module).
3. Vérifie en particulier :
   - noms et relations conformes au modèle ; compositions en cascade ; attributs dérivés non stockés ;
   - aucune entité exposée par un contrôleur ; validation des entrées ; gestion d'erreurs centralisée ;
   - sécurité par rôle conforme aux acteurs (l'admin ne modifie jamais un avis) ;
   - appels externes et IA uniquement depuis le back-end, avec timeout, repli et cache ;
   - pagination des listes ; pas de `FetchType.EAGER` sur une collection ; pas de requête N+1 évidente ;
   - présence de tests pour les services.
4. Réponds avec un tableau court : `Gravité (bloquant / important / mineur) | Fichier:ligne | Problème | Correction proposée`,
   puis une ligne de verdict (prêt à commiter ou non). Pas de recopie de code.
