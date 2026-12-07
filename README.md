# 0815-TodoManager

A server-rendered app for creating todo lists, tracking items and seeing completion progress. Lists and items are stored in memory and cleared when the application restarts.

## Local development

Install the project's Eclipse Temurin 25 and Gradle versions with [Mise](https://mise.jdx.dev/).

```bash
mise trust
mise install
mise exec -- ./gradlew bootRun
```

Open `http://127.0.0.1:8080/`. `GET /health` returns `200 OK` with `UP`.

```bash
mise exec -- ./gradlew spotlessApply       # Format Java sources
mise exec -- ./gradlew check               # Check formatting and run tests
mise exec -- ./gradlew build               # Check and package the application
mise exec -- java -jar build/libs/todomanager.jar
```

## Docker

With Docker and the Compose plugin installed, run the following commands.

```bash
docker compose up --build
curl --fail http://127.0.0.1:8080/health
docker compose down
```

Run the health check in a second terminal. Compose publishes the application on `127.0.0.1:8080`. Keep the unauthenticated application local.

GitHub Actions checks the build and smoke-tests the container on pushes and pull requests. A successful push build on protected `main` publishes the tested image to GHCR with the commit SHA as its tag.

## Browser assets

The app serves HTMX 2.0.11, icons from Lucide 1.88.0, and the Latin Inter variable font from Fontsource 5.3.1. The files and their licenses are in [`src/main/resources/static/vendor`](src/main/resources/static/vendor). Standard links and forms support the full todo workflow with JavaScript disabled.
