#!/usr/bin/env python3
"""
SEMS backend authentication & authorization security tests.

Black-box tests that exercise the live REST API the same way an attacker
would, verifying the security contract:

  * Public endpoints stay public (health, OpenAPI docs).
  * Protected endpoints reject missing / malformed / misused tokens.
  * Login validates credentials and never leaks account state (no 200s for
    bad passwords, no 500s for unknown users).
  * JWTs are signed HS256 by the configured issuer with a `type` claim and
    short-lived expiry.
  * Refresh tokens rotate (old ones become unusable).
  * Logout revokes the access token server-side.
  * RBAC gates admin paths (403 for low-privilege users, pass-through for
    admins).

Requirements: Python 3.8+, `requests`.

Run against a live backend (default http://localhost:8080):

    python tests/security/test-auth-security.py

Environment overrides:
    SEMS_BASE_URL    base URL of the API, e.g. http://localhost:8080/api/v1
    SEMS_USERNAME    admin username            (default: admin)
    SEMS_PASSWORD    admin password            (default: admin123)

Exit code: 0 = all passed, 1 = a test failed.
"""
from __future__ import annotations

import base64
import json
import os
import sys
import time
import unittest
import uuid

import requests

try:
    import pytest  # noqa: F401  (allow `pytest tests/security/` to work)
except ImportError:  # pragma: no cover
    pytest = None

BASE_URL = os.environ.get("SEMS_BASE_URL", "http://localhost:8080/api/v1").rstrip("/")
ADMIN_USER = os.environ.get("SEMS_USERNAME", "admin")
ADMIN_PASS = os.environ.get("SEMS_PASSWORD", "admin123")
TIMEOUT = 10


# ---------------------------------------------------------------------------
# Tiny dependency-free JWT decoder (header + payload; signature is not
# verified here because the Python tests are black-box against the API).
# ---------------------------------------------------------------------------
def b64url_decode(segment: str) -> bytes:
    padding = "=" * (-len(segment) % 4)
    return base64.urlsafe_b64decode(segment + padding)


def decode_jwt(token: str) -> tuple[dict, dict]:
    """Returns (header, payload) from a JWT without verifying the signature."""
    header_b64, payload_b64, _ = token.split(".")
    return json.loads(b64url_decode(header_b64)), json.loads(b64url_decode(payload_b64))


def session() -> requests.Session:
    s = requests.Session()
    s.headers["Accept"] = "application/json"
    return s


class SemsSecurityTestCase(unittest.TestCase):
    """Shared helpers plus live-API assertions."""

    @classmethod
    def setUpClass(cls) -> None:
        cls.http = session()
        try:
            health = cls.http.get(f"{BASE_URL}/../actuator/health", timeout=TIMEOUT)
            if health.status_code != 200:
                raise RuntimeError(f"health returned {health.status_code}")
        except (requests.RequestException, RuntimeError) as exc:
            raise unittest.SkipTest(
                f"SEMS backend is not reachable at {BASE_URL} ({exc}). "
                "Start the backend (and Redis) before running security tests."
            ) from exc

        # Fail fast: if the admin login fails, the seeded data is not what
        # these tests assume — skip rather than reporting false failures.
        cls.admin = cls.login_or_skip(ADMIN_USER, ADMIN_PASS)

    # -- helpers -----------------------------------------------------------

    @classmethod
    def login_or_skip(cls, username: str, password: str) -> dict:
        resp = cls.http.post(
            f"{BASE_URL}/auth/login",
            json={"username": username, "password": password},
            timeout=TIMEOUT,
        )
        if resp.status_code != 200 or not resp.json().get("data", {}).get("accessToken"):
            raise unittest.SkipTest(
                f"login for '{username}' failed ({resp.status_code}). "
                "Confirm the seed data matches admin/admin123."
            )
        return resp.json()["data"]

    def _get(self, path: str, token: str | None, **kwargs) -> requests.Response:
        headers = {}
        if token is not None:
            headers["Authorization"] = f"Bearer {token}"
        return self.http.get(f"{BASE_URL}{path}", headers=headers, timeout=TIMEOUT, **kwargs)

    def _post(self, path: str, body: dict | None = None, token: str | None = None) -> requests.Response:
        headers = {}
        if token is not None:
            headers["Authorization"] = f"Bearer {token}"
        return self.http.post(
            f"{BASE_URL}{path}", json=body, headers=headers, timeout=TIMEOUT
        )

    # -- public surface ----------------------------------------------------

    def test_health_endpoint_is_public(self) -> None:
        resp = self.http.get(f"{BASE_URL}/../actuator/health", timeout=TIMEOUT)
        self.assertEqual(resp.status_code, 200)
        self.assertEqual(resp.json().get("status"), "UP")

    def test_openapi_docs_are_public(self) -> None:
        resp = self.http.get(f"{BASE_URL}/../v3/api-docs", timeout=TIMEOUT)
        self.assertEqual(resp.status_code, 200)
        self.assertIn("openapi", resp.json())

    def test_public_endpoint_ignores_bad_token(self) -> None:
        resp = self._get("/../actuator/health", token="garbage.token.value")
        self.assertEqual(resp.status_code, 200, "public routes must not require auth")

    # -- token enforcement --------------------------------------------------

    def test_protected_endpoint_rejects_missing_token(self) -> None:
        resp = self._get("/employees?page=0&size=5", token=None)
        self.assertEqual(resp.status_code, 401)
        self.assertEqual(resp.json().get("errorCode"), "AUTHENTICATION_FAILED")

    def test_protected_endpoint_rejects_garbage_token(self) -> None:
        resp = self._get("/employees?page=0&size=5", token="not.a.jwt")
        self.assertEqual(resp.status_code, 401)

    def test_refresh_token_cannot_be_used_as_access_token(self) -> None:
        resp = self._get("/employees?page=0&size=5", token=self.admin["refreshToken"])
        self.assertEqual(resp.status_code, 401)
        self.assertEqual(resp.json().get("errorCode"), "REFRESH_TOKEN_USED")

    def test_valid_token_authorizes_protected_read(self) -> None:
        resp = self._get("/employees?page=0&size=5", token=self.admin["accessToken"])
        self.assertEqual(resp.status_code, 200)
        body = resp.json()
        self.assertTrue(body["success"])
        self.assertIn("content", body["data"])

    # -- credential validation ----------------------------------------------

    def test_wrong_password_is_401_with_invalid_credentials(self) -> None:
        resp = self._post("/auth/login", {"username": ADMIN_USER, "password": "definitely-wrong"})
        self.assertEqual(resp.status_code, 401)
        self.assertEqual(resp.json().get("errorCode"), "INVALID_CREDENTIALS")

    def test_unknown_user_is_401_not_500(self) -> None:
        resp = self._post("/auth/login", {"username": f"ghost-{uuid.uuid4().hex[:8]}", "password": "Whatever@123"})
        self.assertEqual(resp.status_code, 401, "unknown users must not produce a 500")

    def test_missing_fields_are_validation_errors(self) -> None:
        resp = self._post("/auth/login", {})
        self.assertIn(resp.status_code, (400, 401))

    # -- JWT integrity -------------------------------------------------------

    def test_access_token_structure_is_secure(self) -> None:
        header, payload = decode_jwt(self.admin["accessToken"])
        self.assertEqual(header.get("alg"), "HS256", "tokens must be signed, not 'none'")
        self.assertEqual(payload.get("iss"), "sems-backend")
        self.assertEqual(payload.get("type"), "access")
        self.assertEqual(payload.get("sub"), ADMIN_USER)
        self.assertIn("SUPER_ADMIN", payload.get("roles", []))
        now_ms = int(time.time() * 1000)
        self.assertGreater(payload["exp"], now_ms)
        self.assertLessEqual(payload["iat"], now_ms)

    def test_access_token_has_short_ttl(self) -> None:
        _, payload = decode_jwt(self.admin["accessToken"])
        ttl_minutes = (payload["exp"] - payload["iat"]) / 60_000
        self.assertLessEqual(ttl_minutes, 60, "access tokens should be short-lived")

    # -- refresh rotation ----------------------------------------------------

    def test_refresh_rotates_tokens_and_revokes_old(self) -> None:
        resp = self._post(f"/auth/refresh?refreshToken={self.admin['refreshToken']}")
        self.assertEqual(resp.status_code, 200)
        new_data = resp.json()["data"]
        self.assertTrue(new_data["accessToken"])
        self.assertTrue(new_data["refreshToken"])

        # Replaying the old refresh token must fail (rotation / replay guard).
        replay = self._post(f"/auth/refresh?refreshToken={self.admin['refreshToken']}")
        self.assertNotEqual(replay.status_code, 200, "replayed refresh tokens must be rejected")
        # The newly issued refresh token is still valid.
        ok = self._post(f"/auth/refresh?refreshToken={new_data['refreshToken']}")
        self.assertEqual(ok.status_code, 200)

    # -- logout revocation ----------------------------------------------------

    def test_logout_revokes_access_token(self) -> None:
        login = self.login_or_skip(ADMIN_USER, ADMIN_PASS)
        token = login["accessToken"]

        logout = self._post("/auth/logout", token=token)
        self.assertEqual(logout.status_code, 200)

        resp = self._get("/employees?page=0&size=5", token=token)
        self.assertEqual(resp.status_code, 401)
        self.assertEqual(resp.json().get("errorCode"), "TOKEN_REVOKED")

    # -- RBAC -----------------------------------------------------------------

    def _provision_employee_user(self) -> dict:
        """Creates a throwaway employee via the API and logs in as them."""
        stamp = uuid.uuid4().hex[:8]
        email = f"sec.user.{stamp}@sems.local"
        resp = self._post(
            "/employees",
            {
                "employeeCode": f"SEC{stamp[:6].upper()}",
                "firstName": "Security",
                "lastName": "Probe",
                "email": email,
                "gender": "MALE",
                "dateOfJoining": "2026-01-01",
                "departmentId": 1,
                "designationId": 5,
                "employmentType": "PERMANENT",
            },
            token=self.admin["accessToken"],
        )
        self.assertIn(resp.status_code, (200, 201), f"employee provisioning failed: {resp.text}")
        temp_password = resp.json()["data"]["tempPassword"]
        return self.login_or_skip(email, temp_password)

    def test_rbac_blocks_low_privilege_user_from_admin_paths(self) -> None:
        employee_login = self._provision_employee_user()
        resp = self._get("/admin/probe", token=employee_login["accessToken"])
        self.assertEqual(resp.status_code, 403)
        self.assertEqual(resp.json().get("errorCode"), "ACCESS_DENIED")

    def test_rbac_low_privilege_user_can_use_own_scope(self) -> None:
        employee_login = self._provision_employee_user()
        # EMPLOYEE role is granted EMPLOYEE:READ, so the directory is reachable.
        resp = self._get("/employees?page=0&size=5", token=employee_login["accessToken"])
        self.assertEqual(resp.status_code, 200)

    def test_admin_role_passes_admin_gate(self) -> None:
        # SUPER_ADMIN clears the /api/v1/admin/** filter; the 404 (no such
        # controller) proves the request was NOT rejected at the RBAC layer.
        resp = self._get("/admin/probe", token=self.admin["accessToken"])
        self.assertNotEqual(resp.status_code, 403)


def _run() -> int:
    suite = unittest.defaultTestLoader.loadTestsFromTestCase(SemsSecurityTestCase)
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    return 0 if result.wasSuccessful() else 1


if __name__ == "__main__":
    sys.exit(_run())
