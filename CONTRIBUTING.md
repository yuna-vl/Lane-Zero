# Contributing to Lane Zero

## Branching Model

- `main` — Demo-ready code only. Never push directly to `main`.
- `develop` — Integration branch where completed features are merged and tested together.
- `feature/<member>-<topic>` — Feature branches created from `develop` (for example: `feature/m4-ai-waypoints`, `feature/m1-game-loop`, `feature/m2-garage-service`).

## Package & File Boundaries

- Members commit **only inside their own package** (and their own `src/test/java` mirror package).
- Each member keeps their own screens and DAOs inside their own package.
- Changes to `com.lanezero.model`, `pom.xml`, or another member's package **must go through a pull request**.

## Pull Requests & Reviews

- Open a pull request from your `feature/<member>-<topic>` branch into `develop`.
- **Every PR must be reviewed and approved by at least one other team member** before merging into `develop`.
- Make sure `./mvnw clean test` passes before requesting a review.
