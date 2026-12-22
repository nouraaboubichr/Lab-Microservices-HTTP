# Lab — Microservices synchrones : Eureka vs Consul

## 1. Architecture
- Service Voiture : 8082, API en mémoire (Toyota Yaris), délai configurable (20 ms).
- Service Client : 8081, trois endpoints identiques en résultat, RestTemplate / Feign / WebClient bloquant.
- Eureka Server : 8761 ; Consul : 8500.
- Java 17+, Maven 3.9+, Spring Boot 3.4.5, Spring Cloud 2024.0.1. Aucune base SQL requise.

## 2. Import IntelliJ
Extraire le ZIP. Ouvrir chaque dossier contenant un pom.xml comme projet Maven. Choisir JDK 17 ou 21.
Les commandes ci-dessous sont à exécuter dans un terminal distinct par service, depuis le dossier de chaque pom.xml. Arrêter avec Ctrl+C avant de changer de mode.

## Partie A — Démarrage avec URL fixe
Dans service-voiture :
    mvn spring-boot:run "-Dspring-boot.run.profiles=fixed"
Dans service-client :
    mvn spring-boot:run "-Dspring-boot.run.profiles=fixed"
Tester les URLs de la section suivante. Aucun serveur discovery nécessaire.

## Parties B/C1 — Mode Eureka
1. Dans eureka-server : mvn spring-boot:run
2. Dans service-voiture : mvn -Peureka clean spring-boot:run "-Dspring-boot.run.profiles=eureka"
3. Dans service-client : mvn -Peureka clean spring-boot:run "-Dspring-boot.run.profiles=eureka"
4. Ouvrir http://localhost:8761 et attendre les deux inscriptions UP (quelques dizaines de secondes possibles).
5. Tester les quatre URLs :
   - http://localhost:8082/api/cars/byClient/1
   - http://localhost:8081/api/clients/1/car/rest
   - http://localhost:8081/api/clients/1/car/feign
   - http://localhost:8081/api/clients/1/car/webclient

Réponse attendue pour ces quatre appels :
    {"id":10,"marque":"Toyota","modele":"Yaris","clientId":1}
Le client utilise le nom SERVICE-VOITURE, et non le port 8082 en mode discovery.
Importer postman/Lab-Microservices.postman_collection.json dans Postman.

## Partie C2 — Migration Consul
Arrêter les trois applications Eureka. Le profil Maven consul retire le starter Eureka (actif par défaut) et active le starter Consul.
Au choix, lancer Consul natif (depuis le dossier de consul.exe ou le PATH) :
    consul agent -dev
Ou avec Docker Desktop, dans le dossier racine :
    docker compose up -d
Puis :
- Dans service-voiture : mvn -Pconsul clean spring-boot:run "-Dspring-boot.run.profiles=consul"
- Dans service-client : mvn -Pconsul clean spring-boot:run "-Dspring-boot.run.profiles=consul"
- Ouvrir http://localhost:8500/ui/ et vérifier SERVICE-CLIENT et SERVICE-VOITURE ainsi que les checks passing.
- Retester les mêmes quatre URLs.
- Dans IntelliJ, sélectionner le profil Maven correspondant dans le panneau Maven et le profil Spring dans les options de lancement.

Si Consul Docker affiche un check critical, vérifier que le conteneur peut joindre l'adresse IP enregistrée par chaque JVM (pare-feu Windows / réseau Docker). Consul natif évite cette particularité. Ne pas désactiver les checks ni déclarer passing artificiellement.
Arrêt du conteneur : docker compose down.

## Partie D — JMeter
Installer JMeter 5.6.x, mettre son dossier bin dans le PATH ou donner le chemin vers jmeter.bat.
Après avoir démarré le mode Eureka ou Consul, préchauffer chaque endpoint par plusieurs appels.
Exemple (terminal, depuis racine du lab) :
    jmeter -n -t jmeter/performance.jmx -Jmethod=rest -Jthreads=10 -Jramp=10 -Jduration=60 -l rest-10.jtl
Remplacer method par feign ou webclient et threads par 50, 100, 200, 500. Ne pas lancer les méthodes en parallèle. Utiliser un nouveau fichier JTL par test.
Automatiser les 15 tests par discovery sous PowerShell :
    powershell -ExecutionPolicy Bypass -File scripts/run-load.ps1 -Discovery eureka
Puis même commande avec -Discovery consul après migration.
Si 500 utilisateurs saturent la machine, relancer avec -Charges 10,50,100,200,300 et le préciser.
Pour calculer les mesures à partir des JTL :
    python scripts/summary.py results/NOM_DU_DOSSIER
Moyenne et P95 calculées sur les réponses réussies, débit sur toutes les requêtes ; rampe comprise dans les mesures. Le taux d'erreur est séparé. Utiliser le même protocole pour tous les essais.
Pour un rapport HTML JMeter : jmeter -g rest-10.jtl -o rapport-rest-10 (dossier de sortie absent ou vide).
Pour un test graphique et une capture : ouvrir performance.jmx dans JMeter, ajouter les propriétés -J lors du lancement JMeter, puis utiliser Rapport agrégé (Aggregate Report). Éviter l'interface graphique pendant les grosses charges.
Un test dure 60 s, rampe 10 s ; répéter idéalement trois fois après échauffement et noter la machine, la version de Java et le délai voiture. Un nouveau processus de test n'est pas une garantie d'état JVM froid identique.

## Partie E — CPU / RAM
Task Manager > Details / Gestionnaire des tâches > Détails : repérer les PID Java du client et de la voiture (jps -l), relever CPU et mémoire pendant les tests à 100/200/500 utilisateurs.
Actuator est actif :
- http://localhost:8081/actuator/metrics
- http://localhost:8081/actuator/metrics/http.server.requests
- http://localhost:8081/actuator/metrics/process.cpu.usage (fraction à multiplier par 100)
- http://localhost:8081/actuator/metrics/jvm.memory.used (octets, à diviser par 1048576 pour MiB, différent de la RAM totale du processus)
- http://localhost:8081/actuator/prometheus
Les mêmes URLs existent sur 8082. Noter la source de la mesure ; ne pas confondre mémoire JVM et mémoire du processus.

## Partie F — Résilience
Le plan JMeter resilience.jmx cible 6000 requêtes/minute (100 req/s, objectif non garanti si les services saturent) sur 120 s :
    jmeter -n -t jmeter/resilience.jmx -Jmethod=rest -Jthreads=100 -Jduration=120 -l panne-voiture-rest.jtl
1. Après stabilisation, arrêter Service Voiture 15 s puis le relancer.
2. Relancer un nouveau test avec un nom JTL unique ; arrêter le serveur discovery 15 s puis le relancer.
3. Relancer un troisième test ; arrêter Service Client 15 s puis le relancer.
4. Répéter pour chaque client HTTP et chaque discovery.
Noter heures exactes d'arrêt, redémarrage et première série de succès stables ; calculer le temps de reprise, taux d'erreur et observation cache. Le code ne comporte ni fallback ni circuit breaker : les erreurs HTTP amont sont traduites en 503 lorsque le client peut répondre. Des timeouts et un cache discovery peuvent retarder les échecs et la reprise. Ne pas supposer un comportement avant mesure.
Pour Consul Docker : docker compose stop puis docker compose start. Pour Eureka : Ctrl+C et mvn spring-boot:run.
En cas de panne du client lui-même, absence de réponse ou connexion refusée est attendue.

## Parties G/H — Résultats et analyse
Les quatre CSV dans resultats-modeles sont vierges pour les résultats mesurés. Ouvrir dans Excel (séparateur point-virgule).
- Comparer moyenne et P95 à charge identique ; calculer le débit maximal observé sans masquer le taux d'échec.
- RestTemplate : impératif ; Feign : interface déclarative ; WebClient : réactif mais bloquant dans ce lab.
- Comparer Eureka et Consul avec le même nombre de threads, même délai et même environnement.
- Discuter échec, cache, délais et reprise à partir des JTL.
- Les mesures ne sont pas fournies : exécuter les tests sur la machine du TP.

## Captures à réaliser
Dashboard Eureka avec les deux services UP ; Postman des 3 clients ; Consul avec checks passing ; JMeter Aggregate Report et graphes HTML ; Task Manager pendant charge ; test de panne et reprise.
