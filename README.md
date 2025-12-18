# Muun-challenge

Lightweight service that validates IPv4 addresses against a curated blocklist. It relies on data from the [ipsum blocklist](https://github.com/stamparm/ipsum), which aggregates malicious IPs from various threat feeds.

## Stack

| Name                                                | Description                                                                      |
|-----------------------------------------------------|----------------------------------------------------------------------------------|
| [Kotlin](https://kotlinlang.org/)                   | Programming language                                                             |
| [Ktor](https://ktor.io/)                            | asynchronous framework for building connected applications (clients and servers) |
| [Koin](https://start.ktor.io/p/koin)                | Provides dependency injection                                                    |
| [PostgreSQL](https://www.postgresql.org/)           | Database                                                                         |
| [HikariCP](https://github.com/brettwooldridge/HikariCP) | Lightweight JDBC connection pool                                                 |
| [Docker](https://www.docker.com/)                   | Containerization platform for packaging and deploying the application                                                               |

## High-level architecture

![High level architecture](images/high_level.png)

## Key Design Decisions

Since blocklisted IP detection may be critical to the business, we prioritize data freshness over availability. Two background services ensure our data stays current:

[BlocklistSyncService.kt](src/main/kotlin/blocklist/service/BlocklistSyncService.kt)
- Checks the blocklist every 15 minutes (configurable) using ETag validation.
- Only downloads the full list when changes are detected.
- Updates both the database and in-memory cache atomically.

[SanityCheckerService.kt](src/main/kotlin/blocklist/service/SanityCheckerService.kt)
- Monitors the health of our upstream data source.
- Tracks consecutive sync failures and invalidates our cache after reaching a threshold.
- **Why this matters**: If GitHub is down or the blocklist becomes unavailable for an extended period, our cached may get outdated. Rather than silently serving outdated threat intelligence that could miss newly-blocked malicious IPs, we explicitly fail and return `null`, alerting consumers that our data reliability has degraded.

![High level sync_](images/sync_high_level.png)

### Implementation details

Fetched _Blocklist_ information is stored in PostgresDB, to guarantee that we're not constantly fetching from the remote source the same information everytime the service gets restarted/updated/killed, avoiding network latency on startup.

We're consuming the [levels/1](https://github.com/stamparm/ipsum/blob/master/levels/1.txt) list, which includes IPs without their occurrence counts—meaning we only know an IP was flagged, but not by how many sources.

We're using the [BlocklistCache.kt](src/main/kotlin/blocklist/data/cache/BlocklistCache.kt) as single source of truth, which is accessed through the [BlocklistRepository.kt](src/main/kotlin/blocklist/data/BlocklistRepository.kt). It's currently implemented using a `HashSet` that guarantees O(1) time complexity for lookup operations, but the implementation could be easily swapped to use Redis/Valkey for a more robust solution. The cache is lazily initialized on the service's first request.

To make sure that we don't provide our clients with stale data, the [SanityCheckerService.kt](src/main/kotlin/blocklist/service/SanityCheckerService.kt) takes in account the following aspects
* ETag comparison - detecting when remote data has changed
* Consecutive failure threshold - invalidating cache after too many sync failures
* Max data age - preventing use of data older than the configured threshold (60 minutes default)

To optimize network efficiency, the [BlocklistSyncService.kt](src/main/kotlin/blocklist/service/BlocklistSyncService.kt) leverages HTTP ETags for conditional requests. Before downloading the complete blocklist, we first retrieve the file's ETag and compare it against our cached version. This ensures we only transfer data when the upstream source has actually changed, significantly reducing bandwidth consumption. (  ~99.9% bandwidth reduction when the blocklist hasn't changed.)

## Out of Scope / Future work
* **IPV6 IPs support**.
  * Not supported right now -> It could be worth adding support in the future.  
* **Authentication**
  * I'm assuming this service runs as an internal microservice behind an API gateway that handles authentication. If it's not the case, we should definitely add an authentication layer.  
* **Custom blocklist sources** 
  * Only supports a single source for fetching the list (ipsum repository).

## Building & running

### Pre-requisites

- Docker (Tested with version 29.1.3)
- Docker Compose ( version v2.35.1-desktop.1)

> ⚠️ **Note**: This application is designed to run in a containerized environment.
> Running locally without Docker is not officially supported.

### Building

To build or run the microservice, you'll first need to create your `.env` file. You may use the already existing template or just
provide your own:

`cp .env.example .env`

After that, you're ready to build the project by running:

`./gradlew jibDockerBuild`

### Running
To run the microservice, simply run:

`docker compose up -d `

### Usage

**Example:**
```bash
curl http://localhost:8080/ips/2.57.121.112
```

## Testing
Simply run 
`./gradlew test`

## Try me out

The service is already deployed and available for testing

```
GET https://muun-challenge-test-production.up.railway.app/ips/{ip}
```

**Example:**
```bash
curl https://muun-challenge-test-production.up.railway.app/ips/2.57.121.112
```
