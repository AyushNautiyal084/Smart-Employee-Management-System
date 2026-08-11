# TLS certificates (nginx gateway)

Place your certificate and key here. This directory is mounted read-only
into the nginx container at `/etc/nginx/ssl` by `docker-compose.prod.yml`.

Expected filenames (see the TLS block in `../nginx.conf`):

- `server.crt` — TLS certificate (optionally full chain)
- `server.key` — private key (keep permissions 0600)

## Self-signed (testing only)

```bash
openssl req -x509 -nodes -newkey rsa:2048 -days 365 \
  -keyout server.key \
  -out server.crt \
  -subj "/CN=localhost"
```

Then uncomment the `443 ssl` server block in `../nginx.conf` and restart nginx.

For production, obtain a certificate from a real CA (Let's Encrypt, etc.)
and never commit these files — this directory is git-ignored.
