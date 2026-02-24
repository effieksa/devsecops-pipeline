# Jenkins Setup Guide

Complete setup instructions for running this pipeline in your own Jenkins instance.

---

## Prerequisites

- Jenkins 2.440+ with the following plugins:
  - **Pipeline** (core)
  - **Kubernetes** — agent pods in EKS
  - **SonarQube Scanner** — SAST integration
  - **JaCoCo** — code coverage reporting
  - **HTML Publisher** — OWASP report rendering
  - **Slack Notification** — deployment notifications
  - **Amazon ECR** — Docker registry authentication
  - **AnsiColor** — colored console output
  - **Blue Ocean** (optional) — modern UI

---

## Required Jenkins Credentials

Configure these in **Manage Jenkins → Credentials → Global**:

| Credential ID | Type | Description |
|---|---|---|
| `aws-ecr-credentials` | AWS Credentials | IAM user with ECR push permissions |
| `sonar-token` | Secret Text | SonarQube authentication token |
| `sonar-url` | Secret Text | SonarQube server URL |
| `argocd-auth-token` | Secret Text | ArgoCD API token |
| `argocd-server-url` | Secret Text | ArgoCD server hostname |
| `helm-values-repo-token` | Secret Text | GitHub PAT for GitOps config repo |
| `slack-token` | Secret Text | Slack bot token |

---

## Environment Variables

Set these in **Manage Jenkins → Configure System → Global Properties**:

```
AWS_ACCOUNT_ID = 123456789012
AWS_REGION     = us-east-1
```

---

## SonarQube Configuration

1. In **Manage Jenkins → Configure System** find **SonarQube servers**
2. Add server named exactly `SonarQube`
3. Set URL and authentication token

The `waitForQualityGate` step in the Jenkinsfile will block the pipeline until SonarQube analysis completes and enforce the quality gate.

---

## Kubernetes Agent Setup

The pipeline runs on Kubernetes agents (pods in EKS). Create the service account:

```bash
kubectl create serviceaccount jenkins-agent -n jenkins
kubectl create clusterrolebinding jenkins-agent \
  --clusterrole=cluster-admin \
  --serviceaccount=jenkins:jenkins-agent
```

---

## Creating the Pipeline Job

1. **New Item** → **Pipeline**
2. Name: `devsecops-pipeline-api`
3. Under **Pipeline**:
   - Definition: **Pipeline script from SCM**
   - SCM: Git
   - Repository URL: `https://github.com/YOUR_USERNAME/devsecops-pipeline.git`
   - Script Path: `jenkins/Jenkinsfile`
4. **Save** → **Build Now**

---

## Blue/Green Deployment Strategy

When deploying to production with `blue-green` strategy, the pipeline:

1. Deploys new version to the **green** environment (inactive)
2. Runs smoke tests against green
3. Switches the load balancer to point to green
4. Keeps blue running for 10 minutes (instant rollback available)
5. Tears down blue after successful verification

To rollback immediately:
```bash
argocd app rollback devsecops-pipeline-api-prod
```
