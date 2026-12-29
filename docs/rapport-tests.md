# Rapport de tests — SmartParking Connect

**Date :** 25 décembre 2026  
**Base d'intégration :** Supabase PostgreSQL, connexion Session pooler  
**Commande d'intégration :** `.\scripts\test-supabase.ps1`  
**Outil :** Maven Surefire / JUnit 5

## Résumé de la dernière exécution

| Catégorie | Exécutés | Réussis | Échecs | Erreurs | Ignorés |
|---|---:|---:|---:|---:|---:|
| Tests d'intégration Supabase | 10 | 9 | 0 | 1 | 0 |
| Tests unitaires | 9 | 9 | 0 | 0 | 0 |
| **Total** | **19** | **18** | **0** | **1** | **0** |

**Verdict :** la commande Maven s'est terminée avec le code `1` (`BUILD FAILURE`). La suite complète n'est donc pas encore validée.

## Scénarios automatisés

| Test | Résultat observé |
|---|---|
| T01 — Entrée valide, session active et place occupée | Réussi |
| T02 — Véhicule inconnu | Réussi |
| T03 — Deuxième entrée du même véhicule refusée | Réussi |
| T04 — Aucune place compatible | Réussi |
| T05 — Sortie après 2 h 15 facturée 15 DH et place libérée | Réussi |
| T06 — Sortie sans session active refusée | Réussi |
| T07 — Place hors service non attribuée | Réussi |
| T08 — Priorité à la place électrique | Réussi |
| T09 — Statistiques comparées au calcul manuel | **Erreur technique** pendant la préparation des données : `An I/O error occurred while sending to the backend` dans `createPlace`. L'assertion des statistiques n'a pas été atteinte. |
| T10 — Rollback après une erreur provoquée | Réussi |

Les neuf tests unitaires complémentaires ont aussi réussi : trois filtres Q13, quatre cas de tarification et deux tests de l'utilitaire générique.

## Essais manuels dans la console

Ces essais sont distincts des tests automatisés ci-dessus.

| Test | Observation manuelle |
|---|---|
| T01 | Entrée de `DD-404-DD` réussie, session 4 sur la place 2 ; sortie effectuée et facturée 5 DH. |
| T02 | Non concluant : la tentative avec `ZZ-999-ZZ` a rencontré `SSL error: Read timed out`. Le test automatisé T02 a réussi. |
| T03 | Réussi : première entrée de `GG-707-GG`, deuxième entrée refusée car une session était active, puis sortie à 5 DH. |
| T04 | Non réalisé correctement : le parking créé avait l'ID 3, mais l'entrée a été tentée avec l'ID 21. Le test automatisé T04 a réussi. |
| T05 | Résultat manuel de 20 DH, au lieu des 15 DH attendus. La durée s'est probablement écoulée au-delà de 2 h 15 entre la mise à jour de l'heure et la sortie ; le test automatisé contrôlé T05 a réussi. |
| T06 | Réussi : la sortie de `TEST-T06` sans session active a été refusée. |
| T07 | Non réalisé correctement : la place 22 a bien été mise `HORS_SERVICE`, mais la création du véhicule a échoué car le propriétaire était vide ; une immatriculation non enregistrée a ensuite été essayée. Le test automatisé T07 a réussi. |
| T08 | Entrée réussie de `HH-808-HH` sur la place électrique 7, état `OCCUPEE` confirmé par la liste. La sortie manuelle a rencontré une erreur technique. Le test automatisé T08 a réussi. |
| T09 | Le menu a affiché les statistiques, mais aucun calcul indépendant complet n'a été consigné. Le test automatisé T09 n'a pas atteint ses assertions. |
| T10 | Validé par le test automatisé ; pas d'équivalent à déclencher directement depuis le menu console. |

## À faire pour finaliser

1. Relancer `.\scripts\test-supabase.ps1` lorsque la connexion au pooler est stable, pour obtenir un résultat complet de T09.
2. Pour les essais manuels T04 et T07, utiliser les bons identifiants et corriger les champs obligatoires.
3. Pour T05 manuel, effectuer la sortie immédiatement après le décalage de l'heure, ou s'appuyer sur le test automatisé qui fixe précisément la durée.
4. Clôturer le stationnement manuel restant de `HH-808-HH` si la connexion le permet, afin de libérer sa place.

Les essais manuels ont aussi laissé des données de démonstration dans le schéma principal : parking `TEST-T04` (ID 3), place PMR (ID 21), véhicule `NON_ELECTRIQUE` ; parking `TEST-T07` (ID 4), place hors service (ID 22) ; et la session active de `HH-808-HH` (session 7, place 7). Après rétablissement de la connexion, clôturer d'abord la session de `HH-808-HH`, puis supprimer les places 21 et 22, le véhicule de test, et enfin les parkings 3 et 4.

## Preuves Maven

Les rapports détaillés sont générés sous `target/surefire-reports/` :

- `smartparking.integration.SupabaseEntreeIntegrationTest.txt`
- `smartparking.integration.SupabaseSortieIntegrationTest.txt`
- `smartparking.integration.SupabaseStatsRollbackIntegrationTest.txt`
- `smartparking.service.ParkingServiceFilterTest.txt`
- `smartparking.service.StationnementServiceTest.txt`
- `smartparking.util.DataUtilsTest.txt`
