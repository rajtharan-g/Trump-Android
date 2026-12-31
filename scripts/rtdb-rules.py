#!/usr/bin/env python3
"""Preview, compare or publish only Realtime Database rules. Preview is offline."""
import argparse
import difflib
import getpass
import json
import os
import sys
from urllib.error import HTTPError, URLError
from urllib.request import HTTPRedirectHandler, Request, build_opener

sys.dont_write_bytecode = True
from queue_rules import RULES, queue_rules

PROJECTS = ("trump-dev", "trump-576bd")


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("project", choices=PROJECTS)
    parser.add_argument("action", nargs="?", choices=("preview", "diff", "publish"), default="preview")
    args = parser.parse_args()
    instance = args.project + "-default-rtdb"
    endpoint = f"https://{instance}.asia-southeast1.firebasedatabase.app/.settings/rules.json"
    payload = RULES.read_bytes()
    proposed = json.loads(payload)
    if proposed["rules"]["rooms"]["_matchmaking"] != queue_rules():
        parser.error("Queue rules differ from scripts/queue_rules.py. Review before publishing.")
    print(args.project, endpoint, RULES, sep="\n")
    if args.action == "preview":
        print("Offline preview. JSON and queue policy checked. No connection made.")
        return

    token = os.environ.get("FIREBASE_ACCESS_TOKEN")
    if not token and sys.stdin.isatty():
        token = getpass.getpass("Short-lived Google OAuth access token: ")
    if not token or any(c.isspace() for c in token):
        parser.error("A Google OAuth access token is required.")
    client = build_opener(NoRedirect())

    def request(method="GET"):
        req = Request(endpoint, method=method, data=payload if method == "PUT" else None,
                      headers={"Authorization": "Bearer " + token, "Content-Type": "application/json"})
        try:
            with client.open(req, timeout=20) as response:
                return json.load(response)
        except HTTPError as exc:
            raise SystemExit(f"{method} failed (HTTP {exc.code}). Check permissions and rules syntax.")
        except URLError:
            raise SystemExit(f"{method} failed. Check connectivity and verify live rules before retrying.")

    current = request()
    if current == proposed:
        print("Already matches. No write needed.")
        return
    def lines(obj):
        return json.dumps(obj, sort_keys=True, indent=2).splitlines()
    print("\n".join(difflib.unified_diff(lines(current), lines(proposed), "live", "local", lineterm="")))
    if args.action == "diff":
        return
    if not sys.stdin.isatty() or input("Type the exact project ID to replace its live rules: ") != args.project:
        raise SystemExit("Cancelled.")
    if request() != current or RULES.read_bytes() != payload:
        raise SystemExit("Rules changed since preview. Review the new diff.")
    request("PUT")
    if request() != proposed:
        raise SystemExit("Published response received but verification failed. Check the console.")
    print("Published and verified", instance)


if __name__ == "__main__":
    main()
