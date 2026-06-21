# Deploying DocHub

> ⚠️ **Not verified in a live cluster.** The Kubernetes manifests in `k8s/` are
> provided as a realistic starting point and have been reviewed by eye, but they
> have **not** been applied to or tested against a real cluster. Treat them as a
> template: review resource sizing, storage classes, ingress annotations, and
> secrets management for your environment before relying on them.
>
> The **supported, verified** way to run DocHub is Docker Compose from the repo
> root (`docker compose up --build`). See the top-level `README.md`.

## Kubernetes (template)

The manifests assume an `ingress-nginx` controller and `cert-manager`. Apply in
order:

```bash
kubectl apply -f k8s/00-namespace.yaml
# Edit k8s/10-config-and-secrets.yaml first — set real secrets and your domain.
kubectl apply -f k8s/10-config-and-secrets.yaml
kubectl apply -f k8s/20-postgres.yaml      # or point COLLABDOC_DATABASE_URL at a managed DB
kubectl apply -f k8s/30-redis.yaml
kubectl apply -f k8s/40-backend.yaml
kubectl apply -f k8s/50-web.yaml
kubectl apply -f k8s/60-ingress.yaml
```

### Before you deploy

1. **Build and push images** to a registry your cluster can pull from, then set
   the `image:` fields in `40-backend.yaml` and `50-web.yaml`:

   ```bash
   docker build -t <registry>/dochub-backend:<tag> ./DocHub-Backend
   docker build -t <registry>/dochub-web:<tag> ./DocHub-Web
   docker push <registry>/dochub-backend:<tag>
   docker push <registry>/dochub-web:<tag>
   ```

2. **Set secrets** in `10-config-and-secrets.yaml` (or use a real secrets
   manager / sealed-secrets): database password, `COLLABDOC_AUTH_JWT_SECRET`,
   and optionally `RESEND_API_KEY`.

3. **Set your domain** in the ConfigMap (`COLLABDOC_APP_URL`,
   `COLLABDOC_CORS_ORIGINS`) and in `60-ingress.yaml`. Keep
   `COLLABDOC_COOKIE_SECURE=true` for HTTPS.

4. **Production data stores:** prefer a managed PostgreSQL (with PITR backups)
   and managed Redis instead of the in-cluster `20-postgres.yaml` / `30-redis.yaml`.

### Architecture note

The web pods serve the SPA and reverse-proxy `/api` and `/ws` to the `backend`
Service (single origin), so no CORS configuration is needed. The backend scales
horizontally; for multi-node WebSocket fan-out, add Redis pub/sub broadcasting
(tracked in `docs/BACKLOG.md`).
