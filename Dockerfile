# =============================================================================
# Multi-stage Dockerfile — Enterprise Security Hardened Build
#
# Security controls:
#   - Multi-stage build: build tools NOT in final image (reduces attack surface)
#   - Distroless base:   no shell, no package manager, minimal CVE exposure
#   - Non-root user:     runs as UID 65532 (nobody) — CIS Docker Benchmark 4.1
#   - Read-only FS:      enforced at Kubernetes level (see deployment.yaml)
#   - No new privileges: set in K8s securityContext
#   - Layer caching:     dependencies cached separately from app code
#
# Build: docker build -t devsecops-pipeline-api:latest .
# Scan:  trivy image devsecops-pipeline-api:latest
# =============================================================================

# ─── Stage 1: Dependency Cache ───────────────────────────────────────────────
# Cache Maven dependencies separately so code changes don't re-download deps
FROM eclipse-temurin:21-jdk-alpine AS deps

WORKDIR /build

# Copy POM first — only re-download deps if POM changes
COPY app/pom.xml .

# Download all dependencies (cached layer)
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -B --no-transfer-progress 2>/dev/null || true


# ─── Stage 2: Build & Test ───────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build

# Copy cached deps
COPY --from=deps /root/.m2 /root/.m2

# Copy source
COPY app/ .

# Build JAR with tests, generate JaCoCo coverage report
RUN --mount=type=cache,target=/root/.m2 \
    mvn clean verify \
    --no-transfer-progress \
    -Pci \
    && echo "✅ Build and tests passed"

# Extract layers for optimized Docker layer caching
# Spring Boot 3.x supports layered JARs for faster image builds
RUN java -Djarmode=layertools \
    -jar target/devsecops-pipeline-api-*.jar extract \
    --destination extracted


# ─── Stage 3: Runtime Image (Distroless) ─────────────────────────────────────
# gcr.io/distroless/java21-debian12:nonroot
#   - No shell (/bin/sh) — attackers cannot exec into container
#   - No package manager — no apt/apk to install tools
#   - Minimal CVE surface (only JRE + distroless base)
#   - nonroot variant: runs as UID 65532 by default
FROM gcr.io/distroless/java21-debian12:nonroot AS runtime

WORKDIR /app

# Copy Spring Boot layered JAR components — each layer cached independently
# Order matters: dependencies change least often → app code changes most often
COPY --from=builder --chown=65532:65532 /build/extracted/dependencies/ ./
COPY --from=builder --chown=65532:65532 /build/extracted/spring-boot-loader/ ./
COPY --from=builder --chown=65532:65532 /build/extracted/snapshot-dependencies/ ./
COPY --from=builder --chown=65532:65532 /build/extracted/application/ ./

# Expose application port
EXPOSE 8080

# USER already set to nonroot (65532) by distroless base image

# JVM settings optimized for containers:
#   -XX:+UseContainerSupport       : Respect container CPU/memory limits
#   -XX:MaxRAMPercentage=75.0      : Use 75% of container memory for heap
#   -XX:+ExitOnOutOfMemoryError    : Crash fast — let K8s restart rather than limp
#   -Djava.security.egd=...        : Faster entropy for SecureRandom (important in containers)
ENTRYPOINT ["java", \
    "-XX:+UseContainerSupport", \
    "-XX:MaxRAMPercentage=75.0", \
    "-XX:+ExitOnOutOfMemoryError", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "-Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:default}", \
    "org.springframework.boot.loader.launch.JarLauncher"]

# Build-time metadata labels (OCI image spec)
ARG BUILD_DATE
ARG GIT_COMMIT
ARG VERSION

LABEL org.opencontainers.image.created="${BUILD_DATE}" \
      org.opencontainers.image.revision="${GIT_COMMIT}" \
      org.opencontainers.image.version="${VERSION}" \
      org.opencontainers.image.title="devsecops-pipeline-api" \
      org.opencontainers.image.description="Enterprise DevSecOps Pipeline Demo API" \
      org.opencontainers.image.vendor="Enterprise Platform Team"
