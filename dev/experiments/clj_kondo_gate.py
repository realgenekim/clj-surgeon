#!/usr/bin/env python3
"""Experimental machine-wide admission wrapper for one analyzer process.

This is evidence code, not an installed entrance. The caller must supply the
absolute analyzer executable after ``--``. The wrapper acquires one advisory
lock, publishes bounded owner evidence, makes the lock descriptor inheritable,
and replaces itself with the analyzer. The analyzer therefore owns the lock
until it exits, even if its original caller dies.
"""

import argparse
import errno
import fcntl
import json
import os
import sys
import time


TEMPORARY_FAILURE = 75


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lock", required=True)
    parser.add_argument("--timeout-ms", required=True, type=int)
    parser.add_argument("--entrance", required=True)
    parser.add_argument("command", nargs=argparse.REMAINDER)
    args = parser.parse_args()
    if args.command[:1] == ["--"]:
        args.command = args.command[1:]
    if not args.command or not os.path.isabs(args.command[0]):
        parser.error("command must start with an absolute executable path")
    if not 1 <= args.timeout_ms <= 120_000:
        parser.error("timeout-ms must be in 1..120000")
    return args


def read_owner(lock_file):
    try:
        lock_file.seek(0)
        return json.loads(lock_file.read() or "{}")
    except (OSError, ValueError):
        return {"status": "owner-evidence-unreadable"}


def main():
    args = parse_args()
    os.makedirs(os.path.dirname(os.path.abspath(args.lock)), exist_ok=True)
    deadline = time.monotonic() + args.timeout_ms / 1000.0
    with open(args.lock, "a+", encoding="utf-8") as lock_file:
        while True:
            try:
                # Use record locking so the cross-runtime witness can exercise
                # the same OS lock family as Java FileChannel.
                fcntl.lockf(lock_file.fileno(), fcntl.LOCK_EX | fcntl.LOCK_NB)
                break
            except OSError as error:
                if error.errno not in (errno.EACCES, errno.EAGAIN):
                    raise
                if time.monotonic() >= deadline:
                    print(
                        json.dumps(
                            {
                                "ok": False,
                                "error_type": "clj-kondo-admission-timeout",
                                "waited_ms": args.timeout_ms,
                                "owner": read_owner(lock_file),
                                "source_unchanged": True,
                            },
                            sort_keys=True,
                        ),
                        file=sys.stderr,
                    )
                    return TEMPORARY_FAILURE
                time.sleep(0.02)

        evidence = {
            "pid": os.getpid(),
            "cwd": os.path.realpath(os.getcwd()),
            "entrance": args.entrance,
            "executable": args.command[0],
            "acquired_monotonic_ns": time.monotonic_ns(),
        }
        lock_file.seek(0)
        lock_file.truncate()
        json.dump(evidence, lock_file, sort_keys=True)
        lock_file.write("\n")
        lock_file.flush()
        os.fsync(lock_file.fileno())

        # Python descriptors are non-inheritable by default. Preserve this one
        # deliberately so the exec'd analyzer, not the wrapper, owns the lock.
        os.set_inheritable(lock_file.fileno(), True)
        os.execve(args.command[0], args.command, os.environ)


if __name__ == "__main__":
    raise SystemExit(main())
