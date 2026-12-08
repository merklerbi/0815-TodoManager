# 0815-TodoManager

A server-rendered app for creating todo lists, tracking items and seeing completion progress. All todo data lives in memory. **Every application or container restart intentionally deletes all lists and items.**

## Local development

Install the project's Eclipse Temurin 25 and Gradle versions with [Mise](https://mise.jdx.dev/).

```bash
mise trust
mise install
mise exec -- ./gradlew bootRun
```

Open `http://127.0.0.1:8080/`. The local server binds to loopback by default. `GET /health` returns `200 OK` with the plain-text body `UP`.

Run the formatting, test and build checks from the repository root. Stop `bootRun` before starting the executable JAR on the same port.

```bash
mise exec -- ./gradlew spotlessApply
mise exec -- ./gradlew check build
mise exec -- java -jar build/libs/todomanager.jar
```

## Docker

Build and run the image with Docker Engine 28 or newer and BuildKit. On older engines, other hosts on the same network segment can reach ports published to localhost. The Dockerfile builds the JAR with the Gradle Wrapper in a Temurin 25 JDK stage. A Temurin 25 JRE stage runs the JAR as UID `10001`. [Docker port publishing](https://docs.docker.com/engine/network/port-publishing/)

```bash
docker build --tag 0815-todomanager:local .
docker run --rm --publish 127.0.0.1:8080:8080 0815-todomanager:local
```

## Docker Compose

```bash
docker compose up --build --detach
curl --fail --retry 20 --retry-all-errors --retry-max-time 30 --max-time 3 http://127.0.0.1:8080/health
docker compose down
```

The application binds to `0.0.0.0` inside the container, while both examples publish port 8080 only on the host's `127.0.0.1`. Keep the unauthenticated application local.

With port 8080 free, run the same container smoke test as CI. It builds and starts the Compose app, verifies `/health` and the rendered list overview, and cleans up its own container and network on exit.

```bash
bash scripts/smoke-container.sh
```

## CI and GHCR

The [CI workflow](.github/workflows/ci.yml) verifies pushes and pull requests with Eclipse Temurin 25 and Gradle caching. It checks the wrapper JAR against Gradle's published checksum. The wrapper verifies the distribution download. CI runs Spotless, tests and the JAR build, then uses the Compose smoke test above.

Only successful pushes to protected `main` and newly created protected `vX.Y.Z` tags on commits in `main` qualify for publication. The publish job loads the image archive from the verification job and pushes it with `GITHUB_TOKEN`. Each image gets the full commit SHA as a tag. A release also gets its version tag.

To enable publication, protect `main` and configure an active tag ruleset for release tags that restricts their creation, updates and deletion to release maintainers. If package permission inheritance is disabled or the package already exists, grant this repository Actions write access to the package. [GitHub rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets) · [GitHub package access](https://docs.github.com/en/packages/learn-github-packages/connecting-a-repository-to-a-package)

Replace `TAG` with a published commit SHA or release tag. For a private package, authenticate Docker to `ghcr.io` with a token that can read the package before pulling. [GitHub Container Registry](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-container-registry)

```bash
image=ghcr.io/merklerbi/0815-todomanager:TAG
docker pull "$image"
docker run --rm --publish 127.0.0.1:8080:8080 "$image"
```

## Browser assets

The app serves HTMX 2.0.11, icons from Lucide 1.88.0, and the Latin Inter variable font from Fontsource 5.3.1. The files and their licenses are in [`src/main/resources/static/vendor`](src/main/resources/static/vendor). Standard links and forms support the full todo workflow with JavaScript disabled.
