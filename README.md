# Tjänsteadresseringskatalogen (TAK)

TAK är en tjänsteadresseringskatalog som används för att hitta vilken tjänsteproducent som hanterar ett tjänstekontrakt för en logisk adress. TAK ingår i SKLTP:s offentligt tillgängliga referensimplementation och kan anpassas till olika miljöer.

## Komponenter

| Modul | Beskrivning |
|---|---|
| `tak-web` | Administrationsgränssnitt byggt med Spring MVC och Thymeleaf |
| `tak-services` | SOAP- och REST-tjänster som exponerar TAK-data och cacheåterställning |
| `tak-monitor` | Bevakar publicerade databasversioner och begär cacheåterställning hos konfigurerade tjänster |
| `tak-integration` | Groovy-baserad export av TAK-data till SFTP |

## Driftsättning

Katalogen `helm/` innehåller en referenskonfiguration för Kubernetes: applikationerna web, services och monitor samt en valfri CronJob för export. Helm-konfigurationen är avsedd att anpassas till målmiljön. Databasuppgifter, tjänsteadresser, bildregister, ingressinställningar och annan miljöspecifik konfiguration anges av den som driftsätter applikationen.

Se [referensen för Helm-värden](doc/helm_values.md) och [konfigurationsguiden för driftsättning](doc/helm_configuration.md). Helm-charten använder Traefik IngressRoute-resurser.

## Bygg och lokal utveckling

Förutsättningar: Java 17 eller senare och Maven 3.8 eller senare. MySQL 8 eller senare krävs för körning mot MySQL. Utvecklingsprofilerna för web och monitor använder en H2-databas i minnet.

Bygg Maven-projektet från repots rot:

```shell
mvn clean package
```

Spring Boot-applikationerna kan köras med profilen `dev` från en IDE eller med Maven. `tak-web` använder port `9090` i utvecklingsprofilen; övriga applikationers portar kan konfigureras via deras Spring-inställningar.

`docker-compose.yml` är endast avsedd för lokal utveckling och används inte vid byggen eller driftsättning. Bygg applikationsartefakterna enligt steget ovan och starta sedan Compose:

```shell
docker compose up --build
```

Compose-filen startar `tak-web`, `tak-services`, `tak-monitor`, MySQL och phpMyAdmin (http://localhost:8081, logga in med databasanvändaren från Compose-filen). Dataexportjobbet ingår inte. För att köra exportjobbet i Kubernetes konfigurerar du den valfria CronJob-resursen i Helm-värdena.
