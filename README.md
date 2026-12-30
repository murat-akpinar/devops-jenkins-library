[![License: GPL v3](https://img.shields.io/badge/license-GPLv3-1a1a1a?style=flat-square&labelColor=1a1a1a&color=8a6f3a)](LICENSE)
[![Built with Claude Code](https://img.shields.io/badge/built%20with-Claude%20Code-1a1a1a?style=flat-square&labelColor=1a1a1a&color=d8b66b)](https://claude.ai/claude-code)
[![Status](https://img.shields.io/badge/status-stable-1a1a1a?style=flat-square&labelColor=1a1a1a&color=2d7a2d)](https://github.com/murat-akpinar/devops-jenkins-library)
[![Jenkins](https://img.shields.io/badge/Jenkins-Shared%20Library-1a1a1a?style=flat-square&labelColor=1a1a1a&color=D33833&logo=jenkins&logoColor=fff)](https://www.jenkins.io/doc/book/pipeline/shared-libraries/)
[![Groovy](https://img.shields.io/badge/Groovy-4.x-1a1a1a?style=flat-square&labelColor=1a1a1a&color=4298B8&logo=apachegroovy&logoColor=fff)](https://groovy-lang.org)
[![Docker](https://img.shields.io/badge/Docker-compose-1a1a1a?style=flat-square&labelColor=1a1a1a&color=2496ED&logo=docker&logoColor=fff)](https://www.docker.com)
[![SonarQube](https://img.shields.io/badge/SonarQube-analysis-1a1a1a?style=flat-square&labelColor=1a1a1a&color=4E9BCD&logo=sonarqube&logoColor=fff)](https://www.sonarsource.com/products/sonarqube/)
[![DockerScan](https://img.shields.io/badge/DockerScan-security%20scan-1a1a1a?style=flat-square&labelColor=1a1a1a&color=1904DA)](https://trivy.dev)
[![Nexus](https://img.shields.io/badge/Nexus-registry-1a1a1a?style=flat-square&labelColor=1a1a1a&color=1B75BB)](https://www.sonatype.com/products/sonatype-nexus-repository)

# Jenkins Shared Library

> Turkce dokumantasyon icin: **[README.TR.md](README.TR.md)**

A shared library for Jenkins CI/CD pipelines containing common functions and configurations.

## Table of Contents

- [Quick Start](#quick-start)
- [Directory Structure](#directory-structure)
- [Installation](#installation)
- [Usage](#usage)
- [Functions](#functions)
- [services.yml Configuration](#servicesyml-configuration)
- [Multi-Server Deployment](#multi-server-deployment)
- [Troubleshooting](#troubleshooting)

---

## Quick Start

### Pre-CI/CD Preparation

Before setting up a CI/CD pipeline, **you must** read `docs/01-cicd-preparation.md` for the required preparation steps:

- Requesting network permissions
- Docker insecure registry settings
- Nexus connection configuration
- SSH key setup

**[CI/CD Pre-Pipeline Preparation Guide →](docs/01-cicd-preparation.md)**

### Using in a New Project

1. **Complete the preparation steps** (`docs/01-cicd-preparation.md`)
2. **Create a Jenkinsfile** (example: `Example/Jenkins_example.groovy`)
3. **Create services.yml** (example: `Example/services_example.yml`)
4. **Create a pipeline job in Jenkins**

For detailed steps: **[Usage Guide →](docs/USAGE_GUIDE.md)**

---

## Directory Structure

```
devops-jenkins-library/
├── vars/                              # Pipeline functions (Groovy)
│   ├── globalConfig.groovy            # Shared config (Nexus, Harbor, Trivy, SonarQube)
│   ├── collectCredentials.groovy      # Credentials collection
│   ├── sonarQubeAnalysis.groovy       # SonarQube analysis
│   ├── sonarQubeQualityGate.groovy    # SonarQube Quality Gate
│   ├── checkTagOnNexus.groovy         # Nexus tag check
│   ├── checkDiff.groovy               # Git diff check
│   ├── imageRevisionChanged.groovy    # Change check based on the registry label
│   ├── imageLabelOnNexus.groovy       # Reads a label value of an image on Nexus
│   ├── servicePathRevision.groovy     # Commit of a service path (submodule-aware)
│   ├── buildLabel.groovy              # "#42 prod-v1.2" label in Build History
│   ├── initializeStage.groovy         # Ready-made stage body: Initialize
│   ├── tagCheckStage.groovy           # Ready-made stage body: Tag Check
│   ├── diffCheckStage.groovy          # Ready-made stage body: Diff Check
│   ├── buildAndPushStage.groovy       # Ready-made stage body: Build & Push
│   ├── runTestsStage.groovy           # Ready-made stage body: Run Tests
│   ├── buildAndPushService.groovy     # Docker build & push
│   ├── pullService.groovy             # Docker image pull to server
│   ├── runTestsInContainer.groovy     # Run tests in container
│   ├── deployService.groovy           # Deploy operation (single service)
│   ├── deployAllServices.groovy       # Deploy all services from services.yml
│   ├── dockerCleanup.groovy           # Safe Docker cleanup on the agent
│   ├── trivyScan.groovy               # DockerScan security scan
│   ├── trivyQualityGate.groovy        # DockerScan Quality Gate check
│   ├── checkovScan.groovy             # Checkov IaC security scan
│   ├── checkovQualityGate.groovy      # Checkov Quality Gate check
│   ├── osvScan.groovy                 # OSV dependency vulnerability scan
│   ├── osvQualityGate.groovy          # OSV Quality Gate check
│   ├── sendEmailNotification.groovy   # Email notification
│   └── emailTeams.groovy              # Team email list
├── Example/                           # Example files
│   ├── Jenkins_example.groovy         # Full Jenkinsfile example
│   ├── services_example.yml          # services.yml example
│   └── sonar-project_example.properties # sonar-project.properties example
├── docs/                              # Documentation
│   ├── 01-cicd-hazirliklari.md       # Pre-CI/CD preparation guide
│   ├── 02-pipeline-kurulumu.md       # Pipeline setup steps
│   ├── 03-jenkins-plugin-kurulumu.md # Required Jenkins plugins
│   ├── KULLANIM_KILAVUZU.md          # Detailed usage guide
│   └── SSS.md                        # Frequently asked questions
├── credentials_test.groovy.example    # Template: bulk load test environment credentials
├── credentials_prod.groovy.example    # Template: bulk load prod environment credentials
└── README.md                          # This file
```

---

## Installation

### 1. Define the Global Library in Jenkins

1. **Manage Jenkins** → **Configure System** → **Global Pipeline Libraries**
2. Click **Add** under **Global Untrusted Pipeline Libraries**
3. Enter the following:
   - **Name**: `devops-jenkins-library`
   - **Default version**: `main`
   - **Retrieval method**: **Modern SCM**
   - **Source Code Management**: **Git**
   - **Project Repository**: URL of this repo
   - **Credentials**: Repo access credentials if required

### 2. Define Jenkins Credentials

**Manage Jenkins** → **Credentials** → **System** → **Global credentials** → **Add Credentials**

| ID | Type | Description |
|----|------|-------------|
| `Nexus_Credentials` | Username with password | Nexus Docker registry username and password |
| `Harbor_Credentials` | Username with password | Harbor registry (optional, leave empty if not used) |

> **Note:** IDs are case-sensitive and must match the `NEXUS_CREDENTIAL_ID` value in `globalConfig.groovy`.

### 3. Required Jenkins Plugins

The following plugins must be installed in Jenkins:

| Plugin | Plugin ID | Why Required |
|--------|-----------|--------------|
| Pipeline (Workflow Aggregator) | `workflow-aggregator` | Declarative Pipeline and `@Library` support |
| Git | `git` | Fetching the shared library from Git |
| Pipeline Utility Steps | `pipeline-utility-steps` | `readYaml`, `readFile`, `writeFile`, `fileExists` |
| SonarQube Scanner | `sonar` | `withSonarQubeEnv()`, `waitForQualityGate()` |
| Email Extension | `email-ext` | HTML email notifications (`emailext`) |
| Credentials Binding | `credentials-binding` | `withCredentials()`, `usernamePassword()` |
| Credentials | `credentials` | Nexus/Harbor credential management |

For installation steps and troubleshooting: **[docs/03-jenkins-plugin-installation.md](docs/03-jenkins-plugin-installation.md)**

---

## Usage

### Basic Usage

```groovy
@Library('devops-jenkins-library') _

pipeline {
    agent { label "linux" }

    parameters {
        choice(name: 'ENVIRONMENT', choices: ['test', 'preprod', 'prod'], description: 'Select deploy environment')
        booleanParam(name: 'FORCE_REBUILD', defaultValue: false, description: 'Force rebuild all images')
        string(name: 'VERSION_TAG', defaultValue: 'test-v1.0', description: 'Image tag to deploy')
    }

    stages {
        stage('Initialize') { steps { initializeStage() } }
        // Other stages...
    }
}
```

Full example: **[Example/Jenkins_example.groovy](Example/Jenkins_example.groovy)**

---

## Functions

### `globalConfig()`

Returns the shared configuration (Nexus, Harbor, SonarQube, Trivy). Edit `globalConfig.groovy` to match your environment.

> **Duplicate build check:** on the first call, if a previous build of the same pipeline is still running (within the last 20 builds), the build is stopped with `error`. Since every Jenkinsfile calls `globalConfig()` in Initialize, there is no need to add `disableConcurrentBuilds()`. If `env.VERSION` is set, the build name becomes `#42 <VERSION>`.

**Return value:**
```groovy
[
    // Nexus REST API (for tag checks)
    NEXUS_URL           : "http://YOUR_NEXUS_IP:8081",
    // Nexus Docker registry (for push/pull)
    NEXUS_REGISTRY_URL  : "http://YOUR_NEXUS_IP:8090",
    REGISTRY_PATH       : "your-registry",
    NEXUS_CREDENTIAL_ID : "Nexus_Credentials",

    // Harbor (optional — leave empty if not used)
    HARBOR_URL          : "",
    HARBOR_REGISTRY_PATH: "",
    HARBOR_CREDENTIAL_ID: "",

    // SonarQube
    SONAR_SERVER        : "your-sonar-server",

    // Trivy — DockerScan: https://github.com/murat-akpinar/DockerScan
    DOCKERSCAN_HOST              : "YOUR_DOCKERSCAN_HOST_IP",
    DOCKERSCAN_SSH_USER          : "your-user",
    DOCKERSCAN_SCRIPT_PATH       : "/app/DockerScan/trigger-nexus.sh",
    DOCKERSCAN_BACKEND_PORT      : "3018",

    // Checkov — IaC security scan
    CHECKOV_ENABLED     : true,                // false → skip step
    CHECKOV_SOFT_FAIL   : false,               // true → pipeline continues if the scan crashes
    CHECKOV_SCRIPT_PATH : "/app/DockScan/trigger-checkov.sh",

    // OSV-Scanner — dependency vulnerability scan
    OSV_ENABLED         : true,                // false → skip step
    OSV_SOFT_FAIL       : false,               // true → pipeline continues if the scan crashes
    OSV_SCRIPT_PATH     : "/app/DockScan/trigger-osv.sh",
]
```

---

### `collectCredentials()`

Automatically collects credentials from the pipeline `environment` block.

**Return value:** `Map<String, String>`

**Features:**
- Automatically filters system variables (`JENKINS_*`, `BUILD_*`, `DO_*`, `GIT_*`, proxy, locale, ssh-agent, etc.; case-insensitive)
- No manual list required
- Variable names are read in a single `sh` step, values via `env."NAME"` from Groovy: values never pass through the shell/log, multi-line credentials (PEM, SSH keys) stay intact
- Mixed-case keys are supported (.NET: `ConnectionStrings__DefaultConnection`)
- If candidate keys exist but all are masked (`***`) or unresolved, the deploy stops with `error`; with no credentials at all it only logs an info line

**Usage:**
```groovy
def credentialsMap = collectCredentials()
deployService([
    // ...
    extraEnvVars: credentialsMap
])
```

---

### `sonarQubeAnalysis(serverName, options)`

Runs SonarQube code analysis. The flow is chosen automatically from the workspace contents:

- **`.sln` found, .NET flow.** Runs `dotnet sonarscanner begin` / `dotnet build` / `end`. Every `.sln` is built inside a single analysis, so no manual selection is needed. Project key/name and the exclusion values are read from `sonar-project.properties`; SonarScanner for .NET (v8+) does not recognise that file and fails the `end` step if it sees it, so it is moved aside for the duration of the analysis and restored afterwards. Properties that are not defined are not passed at all, because an empty `/d:` value triggers an "invalid format" warning.
- **No `.sln` (PHP, Node, Python, ...), generic flow.** Runs plain `sonar-scanner`, which reads `sonar-project.properties` itself.

Additional behaviour:
- Without `.sln`, `.slnx` is tried, then `*.csproj`; csproj files are collected into a temporary solution and built **once**.
- Multi-line values continued with `\` in `sonar-project.properties` (e.g. `sonar.exclusions`) are read correctly in the .NET flow too.
- The scanner cache (`SONAR_USER_HOME`) lives at the agent root and persists across builds. If the scanner ships an embedded Java 21+ JRE, JRE download is skipped.
- `socketTimeout` is 300s (for large reports). Set `SONAR_VERBOSE = '1'` in the project for verbose logs.
- With `USE_EXISTING_IMAGE=true`, analysis and `sonarQubeQualityGate` are skipped.

**Parameters:**
- `serverName` (String): SonarQube server name as defined in Jenkins
- `options` (Map, optional): `dotnetRoot` - .NET SDK root (default: `env.DOTNET_ROOT` or `/home/jenkins/.dotnet`)

> A `sonar-project.properties` file must exist in the project root. See `Example/sonar-project_example.properties`.

```groovy
sonarQubeAnalysis(env.SONAR_SERVER)
sonarQubeAnalysis(env.SONAR_SERVER, [dotnetRoot: '/opt/dotnet'])
```

---

### `sonarQubeQualityGate(config)`

Checks the SonarQube Quality Gate result.

**Parameters (Map, optional):**
- `timeoutMinutes` — upper bound while waiting for the result (default: `10`). If the webhook
  never arrives the step now fails instead of hanging indefinitely and holding an executor.

```groovy
sonarQubeQualityGate()
```

---

### Ready-made stage bodies

`initializeStage()`, `tagCheckStage()`, `diffCheckStage()`, `buildAndPushStage()` and `runTestsStage()` replace the stage bodies that used to be copied into every Jenkinsfile. They read their configuration from `services.yml` and the env variables set by `initializeStage`; no helper functions are needed in the Jenkinsfile. Call them in this order:

```groovy
stage('Initialize')             { steps { initializeStage() } }    // VERSION, APP, GLOBAL_TARGETS, NEXUS_*...
stage('Tag Check on Nexus')     { steps { tagCheckStage() } }      // TAG_EXISTS_<SERVICE>
stage('Diff Check')             { steps { diffCheckStage() } }     // DO_<SERVICE>, PULL_EXISTING
stage('SonarQube Analysis')     { steps { sonarQubeAnalysis(env.SONAR_SERVER) } }
stage('SonarQube Quality Gate') { steps { sonarQubeQualityGate() } }
stage('Build & Push Services')  { steps { buildAndPushStage() } }
stage('Run Tests')              { steps { runTestsStage() } }
```

- `initializeStage` reads the `VERSION_TAG` and `ENVIRONMENT` parameters, `globalConfig()` and `services.yml`; the full list of env variables it sets is at the top of `vars/initializeStage.groovy`. Do not define `VERSION` in the Jenkinsfile's `environment {}` block: a value defined there cannot be overridden.
- When no service changed, `PULL_EXISTING=1` is set: Sonar and the build are skipped, the existing images are still deployed. Sonar can only be skipped if it is called **after** Diff Check.
- `runTestsStage` also runs the tests when `PULL_EXISTING=1`, so an image that failed its tests cannot be deployed untested by re-running the build.
- All of them accept an optional `servicesFile` (default: `SERVICES_FILE` env or `services.yml`).

---

### `checkTagOnNexus(serviceName, version, nexusUrl, registryPath[, credentialId])`

Checks whether the specified tag exists in the Nexus registry.

**Parameters:**
- `serviceName` (String): Service/image name
- `version` (String): Tag version
- `nexusUrl` (String): Nexus REST API URL
- `registryPath` (String): Registry path
- `credentialId` (String, optional): Jenkins credential ID (default: `'Nexus_Credentials'`)

**Return value:** `true` or `false`

```groovy
def exists = checkTagOnNexus(imageName, env.VERSION, env.NEXUS_URL, env.REGISTRY_PATH, env.NEXUS_CREDENTIAL_ID)
```

---

### `checkDiff(servicePath, prevCommit, currCommit)`

Checks for git diff at the specified path(s).

**Parameters:**
- `servicePath` (String or List): Path(s) to check (e.g. `backend/` or `['backend/', 'shared/']`). Returns `1` if *any* of them changed. Empty or omitted, the whole repo is checked.
- `prevCommit` (String): Previous commit hash
- `currCommit` (String): Current commit hash

**Return value:** `1` (changes detected) or `0` (no changes)

**`options.failOpen`** — what to return when there is no baseline (no previous successful commit):
`false` (default) → `0`, "no changes"; `true` → `1`, "unknown, build it". The default is kept for
backward compatibility but is safe in the wrong direction: on a first build nothing is deployed.
If you call the function directly, pass `[failOpen: true]`.

**Submodule support:** if a path is a git submodule (checked out with `--remote`, for example), the superproject's gitlink pointer may never be bumped even though the submodule itself has new commits. For such paths the submodule's current `HEAD` is compared against the SHA last pinned in the superproject, instead of diffing the superproject, so changes are detected without a pointer bump.

> **The baseline is automatically the image's commit label.** With `GIT_PREVIOUS_SUCCESSFUL_COMMIT`, re-selecting a tag (`test-v1.0` → `test-v2.0` → `test-v1.0`) misses the changes in between and deploys the old image. So when `env.VERSION`, `env.NEXUS_URL` and `env.REGISTRY_PATH` are set and the given path belongs to exactly **one** service in `services.yml` (by `diff_paths` or `path`), `checkDiff` ignores `prevCommit` and delegates to `imageRevisionChanged`. With no match it logs the reason and uses `prevCommit`. To disable: `[labelBaseline: false]`.

```groovy
def changed = checkDiff(svc.path, env.GIT_PREVIOUS_SUCCESSFUL_COMMIT, env.GIT_COMMIT)
def multi   = checkDiff(['backend/', 'shared/'], prev, curr)   // multiple paths
```

A path declared as a submodule in `.gitmodules` but not checked out is treated as "changed" (previously it was silently treated as unchanged and the service was never built).

---

### `imageRevisionChanged(config)`

The recommended Diff Check (used by `diffCheckStage`): the baseline is not `GIT_PREVIOUS_SUCCESSFUL_COMMIT` but the `org.opencontainers.image.revision` label **stamped on the image in the registry**. `GIT_PREVIOUS_SUCCESSFUL_COMMIT` is wrong in two cases: when a tag is reused, and in repos using `git submodule update --remote` (gitlink pointer never bumped). Skipping needs enough git history in the checkout; if a shallow clone lacks the labelled commit, the service is built. When `path` is a submodule, extra `diff_paths` are not supported and the service is always built.

`buildAndPushService` stamps this label on every image automatically (via `servicePathRevision`: the submodule's own HEAD for submodules, otherwise the superproject HEAD). Returns `true` (build) when the label is missing, the commit is not in the clone, or the registry is unreachable.

```groovy
def changed = imageRevisionChanged([
    imageName       : imageName,
    version         : env.VERSION,
    path            : svc.path,
    paths           : svc.diff_paths,   // optional: paths to watch (default: path)
    nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
    registryPath    : env.REGISTRY_PATH
])
```

Helpers: `imageLabelOnNexus(serviceName, version, labelKey, nexusRegistryUrl, registryPath[, credentialId])` reads a single label value of an image (`null` if missing); `servicePathRevision(path)` returns the path's commit SHA.

---

### `buildLabel(config = [:])`

Sets the build's display name in Jenkins to `#42 prod-v1.2` and its description to `main · a1b2c3d`.

- `version` (default: `env.VERSION`), `branch` (added to the description, `origin/` stripped), `sha` (default: `env.GIT_COMMIT`)

Call it at the **start** of the Initialize stage, before any `error` checks that may stop the build; otherwise a build that fails such a check stays unlabeled.

```groovy
env.VERSION = params.VERSION_TAG
buildLabel()
```

---

### `buildAndPushService(config)`

Builds a Docker image and pushes it to Nexus and optionally Harbor.

**Parameters (Map):**

| Parameter | Required | Description |
|-----------|----------|-------------|
| `serviceName` | ✅ | Service/image name |
| `version` | ✅ | Tag version |
| `servicePath` | ✅ | Service directory (Docker context) |
| `dockerfile` | ❌ | Dockerfile path (default: `Dockerfile`) |
| `target` | ❌ | Stage to build in a multi-stage Dockerfile (`--target`) |
| `nexusUrl` | ✅ | Nexus REST API URL |
| `nexusRegistryUrl` | ❌ | Nexus Docker registry URL (default: `nexusUrl`) |
| `registryPath` | ✅ | Registry path |
| `jenkinsRegistry` | ❌ | Harbor registry address (`HOST/PROJECT`) |
| `envFile` | ❌ | .env file path |
| `nexusRepoCredentialId` | ❌ | Nexus credential ID (default: `NEXUS_CREDENTIAL_ID`) |
| `harborCredentialId` | ❌ | Harbor credential ID |
| `pushLatest` | ❌ | Also push the `:latest` tag (default: `true`). `:latest` feeds `--cache-from`, so turning it off makes builds colder. |
| `buildArgs` | ❌ | Map passed as `--build-arg` (services.yml: `build_args`), e.g. Next.js `NEXT_PUBLIC_*` |
| `labels` | ❌ | Map stamped as `--label`. `org.opencontainers.image.revision` is added automatically if not given |
| `pullBase` | ❌ | `--pull` to refresh the base image on every build (default: `false`) |
| `noCache` | ❌ | `--no-cache` (default: the `FORCE_REBUILD` parameter) |

```groovy
buildAndPushService([
    serviceName      : imageName,
    version          : env.VERSION,
    servicePath      : svc.path,
    dockerfile       : svc.dockerfile ?: 'Dockerfile',
    nexusUrl         : env.NEXUS_URL,
    nexusRegistryUrl : env.NEXUS_REGISTRY_URL,
    registryPath     : env.REGISTRY_PATH,
    jenkinsRegistry  : env.HARBOR_REGISTRY,
    envFile          : svc.env_file,
    target           : svc.target,       // optional: multi-stage build target
    pushLatest       : svc.push_latest   // optional: false skips the :latest tag
])
```

> The `.env` and secret files generated for the build are removed in an `EXIT` trap, so they don't stay in the workspace even if the build fails.

> The `:latest` tag and the Harbor push are derived from the image reference just pushed to Nexus, not from the local short name, because a parallel job or a cleanup can drop the local tag between steps.

---

### `pullService(config)`

Pulls a Docker image from Nexus to the target server and tags it locally.

**Parameters (Map):**

| Parameter | Required | Description |
|-----------|----------|-------------|
| `serviceName` | ✅ | Service name |
| `imageName` | ❌ | Image name (default: `serviceName`) |
| `version` | ✅ | Tag version |
| `deployIp` | ✅ | Target server IP |
| `nexusUrl` | ✅ | Nexus URL |
| `nexusRegistryUrl` | ❌ | Nexus Docker registry URL |
| `registryPath` | ✅ | Registry path |
| `sshUser` | ❌ | SSH username (default: `your-user`) |
| `nexusCredentialId` | ❌ | Nexus credential ID |

```groovy
pullService([
    serviceName      : svc.name,
    imageName        : imageName,
    version          : env.VERSION,
    deployIp         : ip,
    nexusUrl         : env.NEXUS_URL,
    nexusRegistryUrl : env.NEXUS_REGISTRY_URL,
    registryPath     : env.REGISTRY_PATH,
    sshUser          : svc.ssh_user ?: 'your-user'
])
```

---

### `runTestsInContainer(config)`

Runs tests inside a container.

**Parameters (Map):**
- `serviceName` (String): Service/image name
- `version` (String): Tag version
- `nexusUrl` (String): Nexus URL
- `nexusRegistryUrl` (String, optional): Nexus Docker registry URL
- `registryPath` (String): Registry path
- `deployIp` (String): Test server IP
- `testCommand` (String): Test command

```groovy
runTestsInContainer([
    serviceName      : imageName,
    version          : env.VERSION,
    nexusUrl         : env.NEXUS_URL,
    nexusRegistryUrl : env.NEXUS_REGISTRY_URL,
    registryPath     : env.REGISTRY_PATH,
    deployIp         : testTarget,
    testCommand      : svc.test_command
])
```

---

### `deployService(config)`

Deploys a service to the target server.

**Parameters (Map):**

| Parameter | Required | Description |
|-----------|----------|-------------|
| `serviceName` | ✅ | Service name |
| `version` | ✅ | Tag version |
| `appName` | ✅ | Application name (deploy path: `/app/<appName>/`) |
| `deployIp` | ✅ | Deploy server IP |
| `nexusUrl` | ✅ | Nexus URL |
| `registryPath` | ✅ | Registry path |
| `dockerComposeFile` | ❌ | Docker Compose file (default: `docker-compose.yml`) |
| `dockerComposeRemoteFile` | ❌ | Name to use on the remote server |
| `envFile` | ❌ | .env file path |
| `extraFiles` | ❌ | Additional files/directories list |
| `extraEnvVars` | ❌ | Extra environment variables (credentials) |
| `shouldPull` | ❌ | Pull Docker image (default: `false`) |
| `imageName` | ❌ | Docker image name (default: `serviceName`) |
| `sshUser` | ❌ | SSH username (default: `your-user`) |
| `sshPort` | ❌ | SSH port (default: `22`) |
| `runCompose` | ❌ | Run `docker compose up -d` (default: `true`) |
| `composeWaitTimeout` | ❌ | `--wait-timeout` for `docker compose up --wait`, in seconds (default: `420`) |
| `pruneImages` | ❌ | After compose, remove old version tags of **only the images deployed in this build** on the deploy host (default: `true`). Tags used by containers are never touched. |
| `forceRecreate` | ❌ | `up -d --force-recreate` (default: `true`). Prevents an unchanged nginx from keeping stale upstream IPs (502). Set `false` if the compose has DB/Redis that must not be recreated. |
| `composeWait` | ❌ | Use `up -d --wait` (default: `true`). Set `false` for projects with a migration/init container that runs and exits — `--wait` fails on such a container. |
| `pruneDangling` | ❌ | Prune dangling images after compose (default: `true`) |

**Compose behaviour:** `docker compose down` is no longer run, because it caused unnecessary downtime and `up -d` already recreates only the containers whose config or image changed. Instead of a fixed `sleep`, `up -d --wait` waits until containers are healthy (or running, when no healthcheck is defined) and fails the step otherwise. After compose, `docker image prune -f` removes only images left dangling by the new deploy; images still bound to another tag are untouched. Copying the compose file and running it are tracked separately, so when several services share a host the file is copied by the first service while only the last one runs `up`.

In addition: if `--wait` returns early with "unhealthy", the status is polled again until `composeWaitTimeout` expires (slow-starting services don't fail by mistake); compose logs are printed on failure too. For `./dir:/var/log/...` bind mounts in the compose file, the host directory is created and the non-root container user gets write access via `setfacl` (requires the `acl` package on the host). If an `extra_files` destination is too shallow for `rm -rf` (like `/app/<appName>`), the deploy is stopped. `.env` values are written in double quotes, so passwords containing `"`, `\` or `$` stay intact.

Two checks run before `compose up`: (1) if the compose file uses a `${VAR}` that is missing from `.env`, the deploy is **stopped**, because compose silently turns it into an empty string. If it is meant to be empty, write `${VAR:-}`. (2) Any `<image>:<version>` compose needs that is missing on the host (not pulled because it did not change in this build) is pulled from Nexus.

```groovy
deployService([
    serviceName             : imageName,
    version                 : env.VERSION,
    appName                 : env.APP,
    deployIp                : ip,
    nexusUrl                : env.NEXUS_URL,
    registryPath            : env.REGISTRY_PATH,
    dockerComposeFile       : svc.docker_compose_file ?: 'docker-compose.yml',
    dockerComposeRemoteFile : svc.docker_compose_remote_file ?: 'docker-compose.yml',
    envFile                 : svc.env_file,
    extraEnvVars            : credentialsMap,
    extraFiles              : svc.extra_files,
    shouldPull              : false,
    sshUser                 : svc.ssh_user ?: 'your-user',
    sshPort                 : svc.ssh_port ?: 22,
    runCompose              : true,
    pruneImages             : false
])
```

---

### `deployAllServices(config)`

Deploys every service in `services.yml` to its target hosts. It replaces the hand-written pull + deploy loop: all images are pre-pulled, then only the services that changed are deployed, and `docker compose up` is guaranteed to run **exactly once per host** (resolved through the last service deploying to that host, so services with different `deploy_targets` are handled correctly).

**Parameters (Map):**

| Parameter | Required | Description |
|-----------|----------|-------------|
| `appName` | ✅ | Application name (deploy path: `/app/<appName>/`) |
| `version` | ✅ | Tag version |
| `nexusUrl` | ✅ | Nexus URL |
| `registryPath` | ✅ | Registry path |
| `nexusRegistryUrl` | ❌ | Nexus Docker registry URL (default: `nexusUrl`) |
| `nexusCredentialId` | ❌ | Nexus credential ID (default: `NEXUS_CREDENTIAL_ID`) |
| `credentialsMap` | ❌ | Credentials written into `.env` (from `collectCredentials()`) |
| `servicesFile` | ❌ | services.yml path (default: `SERVICES_FILE` env or `services.yml`) |
| `pruneImages` / `forceRecreate` | ❌ | Passed through to `deployService` (if omitted, its default: `true`) |
| `composeWaitTimeout` | ❌ | Passed through to `deployService` (seconds, default: `420`) |
| `sshUser` / `sshPort` | ❌ | Fallbacks used when the service does not define its own |

Target hosts are resolved in this order: `DEPLOY_TARGETS` env, the service's own `deploy_targets`, `GLOBAL_TARGETS` (set by the Initialize stage from `environments.<env>`), then `IP1`..`IP4`.

> `credentialsMap` is passed to **every** deployed service, not only the first one. All services share the same `/app/<appName>/.env`, so restricting it to the first service silently skipped credential updates whenever a later service was the one that changed.

```groovy
deployAllServices([
    appName         : env.APP,
    version         : env.VERSION,
    nexusUrl        : env.NEXUS_URL,
    nexusRegistryUrl: env.NEXUS_REGISTRY_URL,
    registryPath    : env.REGISTRY_PATH,
    credentialsMap  : collectCredentials(),
    pruneImages     : false
])
```

---

### `dockerCleanup(config)`

Frees disk space on the Jenkins agent after a build.

Only dangling images and the build cache are pruned; tagged images are left alone. (`docker system prune -af` removed images the Deploy stage had not pulled yet and broke the deploy.) If `keepVersion` (or `env.VERSION`) is set and `services.yml` exists, every image listed there also has its **older tags** removed, so the project name never has to be written into the Jenkinsfile, and images belonging to other projects or base images (node, dotnet, ...) on a shared agent are never touched.

**Parameters (Map, all optional):**

| Parameter | Description |
|-----------|-------------|
| `keepVersion` | Tag to keep (default: `env.VERSION`) |
| `pruneBuilder` | Also prune the BuildKit cache (default: `false`). Enabling it destroys the build cache and cancels out the `--cache-from` win in `buildAndPushService`. |
| `servicesFile` | services.yml path (default: `SERVICES_FILE` env or `services.yml`) |

```groovy
dockerCleanup()
```

> For a full cleanup, call it **after** the Deploy stage, otherwise images that have not been pulled yet may be removed.

**extraFiles Formats:**
```yaml
extra_files:
  - default.conf                    # → /app/myapp/default.conf
  - nginx/nginx.conf                # → /app/myapp/nginx.conf (basename)
  - backend                         # → /app/myapp/backend/ (directory)
  - src: webrtc/config.env          # Map format
    dest: /app/myapp/config.env     # Custom destination path
```

---

### `trivyScan(tag)`

Triggers a DockerScan security scan on built images. Services whose `DO_` flag is `'1'` (built) are scanned; if nothing changed (`PULL_EXISTING=1`, except with `USE_EXISTING_IMAGE`) all services are scanned.

**Parameters:**
- `tag` (String): Image tag to scan

> A `services.yml` file must exist in the project root.

> This function SSH-connects to the Trivy host and runs the scan via the **[DockerScan](https://github.com/murat-akpinar/DockerScan)** trigger script. DockerScan must be installed and running on the host defined in `DOCKERSCAN_HOST`.

```groovy
trivyScan(env.VERSION)
```

---

### `trivyQualityGate(projectName, grade)`

Queries the DockerScan Dashboard API to check the security grade of the project.

**Parameters:**
- `projectName` (String): Project name in DockerScan Dashboard (usually `env.APP`)
- `grade` (String, optional): Minimum passing grade (default: `'C'`)

**Grade scale:** `A` (best) → `B` → `C` → `D` → `F` (worst)

```groovy
trivyQualityGate(env.APP, 'C')  // A, B, C pass; D, F fail the pipeline
trivyQualityGate(env.APP, 'D')  // A, B, C, D pass; only F fails
```

---

### `checkovScan(tag)`

Runs a Checkov IaC (Infrastructure as Code) security scan over all built services. Reads `services.yml` internally and scans services whose `DO_` flag is `'1'`; if nothing changed (`PULL_EXISTING=1`, except with `USE_EXISTING_IMAGE`) all services are scanned.

**Parameters:**
- `tag` (String): Image tag to scan

**Controlled via `globalConfig()`:**

| Key | Default | Description |
|-----|---------|-------------|
| `CHECKOV_ENABLED` | `true` | `false` → skip step |
| `CHECKOV_SOFT_FAIL` | `false` | `true` → pipeline continues if the scan crashes |
| `CHECKOV_SCRIPT_PATH` | `/app/DockerScan/trigger-checkov.sh` | Trigger script path on remote host |
| `DOCKERSCAN_HOST` | `YOUR_DOCKERSCAN_HOST_IP` | Remote scan host |
| `DOCKERSCAN_SSH_USER` | `your-user` | SSH username |

```groovy
checkovScan(env.VERSION)
```

---

### `checkovQualityGate(projectName, grade)`

Queries the DockerScan Dashboard API to check the Checkov security grade of the project. The grade is calculated from the pass rate of IaC checks.

**Parameters:**
- `projectName` (String): Project name in DockerScan Dashboard (usually `env.APP`)
- `grade` (String, optional): Minimum passing grade (default: `'C'`)

**Grade scale:** `A` (best) → `B` → `C` → `D` → `F` (worst)

**Grade calculation from pass rate:**

| Grade | Pass Rate |
|-------|-----------|
| A | 100% |
| B | ≥ 90% |
| C | ≥ 75% |
| D | ≥ 50% |
| F | < 50% |

```groovy
checkovQualityGate(env.APP, 'C')  // A, B, C pass; D, F fail the pipeline
checkovQualityGate(env.APP, 'D')  // A, B, C, D pass; only F fails
```

---

### `osvScan(tag)`

Runs an OSV-Scanner dependency vulnerability scan over all built services. Reads `services.yml` internally and scans services whose `DO_` flag is `'1'`; if nothing changed (`PULL_EXISTING=1`, except with `USE_EXISTING_IMAGE`) all services are scanned.

**Parameters:**
- `tag` (String): Image tag to scan

**Controlled via `globalConfig()`:**

| Key | Default | Description |
|-----|---------|-------------|
| `OSV_ENABLED` | `true` | `false` → skip step |
| `OSV_SOFT_FAIL` | `false` | `true` → pipeline continues if the scan crashes |
| `OSV_SCRIPT_PATH` | `/app/DockerScan/trigger-osv.sh` | Trigger script path on remote host |
| `DOCKERSCAN_HOST` | `YOUR_DOCKERSCAN_HOST_IP` | Remote scan host |
| `DOCKERSCAN_SSH_USER` | `your-user` | SSH username |

```groovy
osvScan(env.VERSION)
```

---

### `osvQualityGate(projectName, grade)`

Queries the DockerScan Dashboard API to check the OSV-Scanner security grade of the project.

**Parameters:**
- `projectName` (String): Project name in DockerScan Dashboard (usually `env.APP`)
- `grade` (String, optional): Minimum passing grade (default: `'C'`)

**Grade scale:** `A` (best) → `B` → `C` → `D` → `F` (worst)

```groovy
osvQualityGate(env.APP, 'C')  // A, B, C pass; D, F fail the pipeline
osvQualityGate(env.APP, 'D')  // A, B, C, D pass; only F fails
```

---

### `sendEmailNotification(config)`

Sends HTML email notifications for pipeline results. Automatically resolves team keys defined via `emailTeams()` to email addresses.

The environment in the e-mail comes from the `ENVIRONMENT` parameter; without it, it is guessed from the job name. The version row shows `env.VERSION` and the commit (the commit is omitted when `USE_EXISTING_IMAGE=true`).

**Parameters (Map, all optional):**
- `status` (String): `'success'`, `'failure'` or `'aborted'` (default: the build result)
- `appName` (String): Application name (default: `env.APP`)
- `recipientEmail` (String): Address or `emailTeams()` key, comma-separated for several (default: `env.RECIPIENT_EMAIL`)

```groovy
post {
    always  { sendEmailNotification(recipientEmail: 'Team_1, Team_2') }
    cleanup { cleanWs() }
}
```

---

### `emailTeams()`

Returns a map of team name → email address. Used automatically by `sendEmailNotification()`.

**Return value:** `Map<String, String>`

Fill in `emailTeams.groovy` with your team list and email addresses:

```groovy
def call() {
    return [
        'Team_1': 'dev1@company.com, dev2@company.com',
        'Team_2': 'ops@company.com',
    ]
}
```

Used in the Jenkinsfile as `sendEmailNotification(recipientEmail: 'Team_1, Team_2')`.

---

## services.yml Configuration

`services.yml` defines the project configuration, environments, and services.

### Full Structure

```yaml
app_name: my-project                   # Application name (deploy path: /app/my-project/)

environments:                          # Deploy targets per environment
  test:
    deploy_targets:
      - 192.168.1.10
      - 192.168.1.11
  preprod:
    deploy_targets:
      - 192.168.2.10
  prod:
    deploy_targets:
      - 192.168.3.10

services:
  - name: backend                      # Service name (required)
    path: backend/                     # Service directory — for git diff (required)
    dockerfile: Dockerfile             # Dockerfile path (required)
    image_name: myapp_backend          # Docker image name (required)
    env_file: backend/.env             # .env file path (optional)
    docker_compose_file: docker-compose.yml       # Compose file (optional)
    docker_compose_remote_file: docker-compose.yml # Remote file name (optional)
    extra_files:                       # Additional files/directories (optional)
      - { src: "default.conf", dest: "/app/my-project/default.conf" }
    ssh_user: your-user                # SSH username (optional)
    test_command: "npm test"           # Test command (optional)

  - name: frontend
    path: frontend/
    dockerfile: Dockerfile
    image_name: myapp_frontend
    env_file: frontend/.env
```

### Field Reference

**Top-level Fields:**

| Field | Required | Description |
|-------|----------|-------------|
| `app_name` | ✅ | Application name (read as `env.APP` in the pipeline) |
| `environments` | ✅ | Deploy targets per environment |

**Service Fields:**

| Field | Required | Description |
|-------|----------|-------------|
| `name` | ✅ | Service name |
| `path` | ✅ | Service directory (for git diff) |
| `diff_paths` | ❌ | List of paths watched by git diff (default: `path`) |
| `dockerfile` | ✅ | Dockerfile path |
| `image_name` | ✅ | Docker image name |
| `env_file` | ❌ | .env file path (copied from Git for the first service) |
| `docker_compose_file` | ❌ | Compose file path |
| `docker_compose_remote_file` | ❌ | Name to use on the remote server |
| `extra_files` | ❌ | Additional files/directories list |
| `ssh_user` | ❌ | SSH username |
| `test_command` | ❌ | Test command (run in the Run Tests stage) |

### .env File Management

- **First service:** If `env_file` is specified, the file from Git is used; `VERSION` and credentials are added/updated
- **Other services:** The existing `.env` on the server is read; only `VERSION` is updated
- All services share the common `/app/<app_name>/.env` file

---

## Multi-Server Deployment

Deploy targets are read from the `environments` section of `services.yml`:

```yaml
environments:
  test:
    deploy_targets:
      - 192.168.1.10
      - 192.168.1.11
  prod:
    deploy_targets:
      - 192.168.3.10
```

The pipeline uses the `deploy_targets` list for the selected `ENVIRONMENT` parameter (`test`, `preprod`, `prod`) and deploys to all targets sequentially.

---

## Troubleshooting

**services.yml not found:**
- Ensure the file is in the project root directory
- Ensure it has been committed to Git

**Shared library not found:**
- Jenkins → Manage Jenkins → Configure System → Global Pipeline Libraries
- Check that `devops-jenkins-library` is defined

**readYaml error:**
- Check that the Pipeline Utility Steps plugin is installed

**extra_files not being copied:**
- Check that `extra_files` is defined in `services.yml`
- Check logs for the `extra file/directory will be copied...` message

For detailed troubleshooting: **[docs/FAQ.md](docs/FAQ.md)**

---

## Documentation

- **[docs/01-cicd-preparation.md](docs/01-cicd-preparation.md)** — Pre-CI/CD pipeline preparation guide
- **[docs/02-pipeline-setup.md](docs/02-pipeline-setup.md)** — Pipeline setup steps
- **[docs/03-jenkins-plugin-installation.md](docs/03-jenkins-plugin-installation.md)** — Required Jenkins plugins and configuration
- **[docs/USAGE_GUIDE.md](docs/USAGE_GUIDE.md)** — Detailed usage guide
- **[docs/FAQ.md](docs/FAQ.md)** — Frequently asked questions
- **[Example/Jenkins_example.groovy](Example/Jenkins_example.groovy)** — Full Jenkinsfile example
- **[Example/services_example.yml](Example/services_example.yml)** — services.yml example

---

## Contributing

1. Make your changes
2. Test them
3. Open a Pull Request

---

## License

This project is for corporate use.

---

## Behaviour Changes

Bu sürümde varsayılan davranışı etkileyen değişiklikler. Kütüphaneyi sürüm etiketiyle
sabitlemek için: `@Library('devops-jenkins-library@v2.0') _`

| Değişiklik | Etki | Geri alma |
|-----------|------|-----------|
| `docker compose down` artık çalıştırılmıyor; yerine `up -d --wait` | Deploy kesintisi azalır; container'lar sağlıklı olana kadar beklenir | `composeWait: false` |
| `--wait` / `--wait-timeout` yalnızca host'un Compose sürümü destekliyorsa eklenir (≥ 2.1.1 / ≥ 2.17) | Eski host'larda sessizce düz `up -d`'ye dönülür | — (otomatik) |
| Compose sonrası deploy host'unda `docker image prune -f` | Yeni deploy'un dangling bıraktığı imajlar silinir; host geneli çalışır | `pruneDangling: false` |
| `buildAndPushService` artık Nexus'a `docker login` yapıyor | Agent'ın pipeline dışında login edilmiş olması gerekmiyor | — |
| Build'e `BUILDKIT_INLINE_CACHE=1` eklendi | `--cache-from` gerçekten çalışıyor (önceden sessizce boşa gidiyordu) | — |
| `dockerCleanup` artık BuildKit cache'ini **silmiyor** | Sonraki build'ler daha hızlı | `pruneBuilder: true` |
| `collectCredentials` adında rakam geçen değişkenleri de topluyor | `AWS_S3_SECRET`, `DB2_PASSWORD` gibi credential'lar önceden **sessizce atlanıyordu**; artık `.env`'e yazılıyorlar | — |
| `sonarQubeQualityGate` 10 dakikalık timeout ile çalışıyor | Webhook gelmezse adım süresiz asılı kalmıyor | `timeoutMinutes: N` |
| checkov/osv quality gate yalnızca bu build'in tag'ini değerlendiriyor | Eski bir tag'in kötü notu sonraki build'leri fail ettirmiyor | — |
| Checkov/OSV taramasına `.env`, `node_modules`, `.git` vb. **gönderilmiyor** | Sırlar tarama sunucusunda kalmıyor, yükleme hızlanıyor | — |
| Tüm `ssh`/`scp` çağrıları bağlantı çoğullama kullanıyor | Deploy başına ~100 SSH handshake yerine host başına tek oturum | `sshOptions([multiplex: false])` |
| Diff Check baseline'ı artık imajın commit label'ı; eski Jenkinsfile'lardaki `checkDiff` çağrıları da otomatik geçer | Tag tekrar kullanıldığında eski imaj deploy edilmiyor; label'ı olmayan imajlar bir kez yeniden build edilir | `checkDiff(..., [labelBaseline: false])` |
| Compose'da kullanılıp `.env`'de olmayan `${VAR}` deploy'u durduruyor | Boş şifre/port ile "başarılı" deploy olmuyor | `${VAR:-}` |
| `composeWaitTimeout` varsayılanı 180 → 420 sn | Yavaş açılan servisler yanlışlıkla fail olmuyor | `composeWaitTimeout: 180` |
| `PULL_EXISTING=1` iken Sonar analizi ve gate atlanıyor | Değişiklik yokken tekrar tarama yapılmıyor (Diff Check'ten sonra çağrılıyorsa) | — |
| Checkov/OSV taraması çökerse build duruyor (`*_SOFT_FAIL` varsayılanı `true` → `false`) | Gate, eski bir taramanın kaydıyla "geçti" demiyor. DockerScan'e ulaşılamazken yayın da çıkamaz | `CHECKOV_SOFT_FAIL: true`, `OSV_SOFT_FAIL: true` (gate "DOĞRULANMADI" uyarısı basar) |
| Hiçbir servis değişmediğinde de taramalar çalışıyor (`USE_EXISTING_IMAGE` hariç) | Taraması çöken build yeniden başlatılınca tarama atlanmıyor | — |
| Sunucudaki `/app/<app>/.env` izni `600` | Şifreleri sunucudaki diğer kullanıcılar okuyamıyor. `.env`'i container'a mount eden ya da compose'u başka bir kullanıcıyla çalıştıran projelerde okuma hatası verebilir | — |
| DockerScan bağlantısı `StrictHostKeyChecking=accept-new` (agent'ta OpenSSH ≥ 7.6) | Host anahtarı değişirse bağlantı durur; sunucu yeniden kurulduysa agent'ta `ssh-keygen -R <host>` | — |
| E-postadaki ortam `ENVIRONMENT` parametresinden alınıyor; sürüm satırı eklendi | Job adında "prod" geçmeyen prod yayını "TEST" diye bildirilmiyor | — |

**Güvenlik düzeltmesi:** `pullService`, `runTestsInContainer` ve `trivyScan` Nexus şifresini
shell komut satırına gömüyordu; değer agent'ta (ve DockerScan sunucusunda) `ps aux` ile
okunabiliyordu. Artık stdin üzerinden aktarılıyor. Şifresinde tek tırnak bulunan kurulumlar
önceden çalışmıyordu, artık çalışıyor. `checkTagOnNexus` ve `imageLabelOnNexus` da artık
`curl -u` kullanmıyor.

**Doğrulama:** `groovy tools/syntax-check.groovy` ile `vars/` sözdizimi denetlenir; her
push/PR'da GitHub Actions üzerinden otomatik çalışır.
