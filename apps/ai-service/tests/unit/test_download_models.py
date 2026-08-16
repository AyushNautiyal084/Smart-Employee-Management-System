"""Tests for download_models script."""

from __future__ import annotations

import tempfile
from pathlib import Path

import pytest

from scripts.download_models import EXPECTED_FILES, _all_present, _target_dir


class TestAllPresent:
    def test_all_files_present_and_non_empty(self, tmp_path: Path) -> None:
        target = _target_dir(tmp_path, "buffalo_l")
        target.mkdir(parents=True)
        for f in EXPECTED_FILES:
            (target / f).write_bytes(b"x" * 100)
        assert _all_present(target) is True

    def test_missing_directory(self, tmp_path: Path) -> None:
        target = _target_dir(tmp_path, "buffalo_l")
        assert _all_present(target) is False

    def test_directory_exists_but_empty(self, tmp_path: Path) -> None:
        target = _target_dir(tmp_path, "buffalo_l")
        target.mkdir(parents=True)
        assert _all_present(target) is False

    def test_one_file_missing(self, tmp_path: Path) -> None:
        target = _target_dir(tmp_path, "buffalo_l")
        target.mkdir(parents=True)
        for f in EXPECTED_FILES[:-1]:
            (target / f).write_bytes(b"x" * 100)
        assert _all_present(target) is False

    def test_one_file_zero_bytes(self, tmp_path: Path) -> None:
        target = _target_dir(tmp_path, "buffalo_l")
        target.mkdir(parents=True)
        for f in EXPECTED_FILES:
            (target / f).write_bytes(b"x" * 100)
        (target / EXPECTED_FILES[0]).write_bytes(b"")
        assert _all_present(target) is False