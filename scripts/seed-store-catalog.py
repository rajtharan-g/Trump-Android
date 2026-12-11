#!/usr/bin/env python3
"""Publish the avatar catalog and store listings to Firestore."""

import argparse
import json
import os
from pathlib import Path
from urllib.error import HTTPError
from urllib.parse import quote, urlencode
from urllib.request import Request, urlopen


def firestore_field(value):
    if isinstance(value, bool):
        return {"booleanValue": value}
    if isinstance(value, int):
        return {"integerValue": str(value)}
    if isinstance(value, str):
        return {"stringValue": value}
    raise TypeError(f"Unsupported field type: {type(value).__name__}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project", required=True)
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument(
        "--apply-pricing",
        action="store_true",
        help="Also update price, rarity, and order on existing listings.",
    )
    parser.add_argument(
        "--publish-avatar-catalog",
        action="store_true",
        help="Publish the local avatar definitions and unlock requirements.",
    )
    args = parser.parse_args()
    docs = Path(__file__).resolve().parents[1] / "docs"
    listings = json.loads((docs / "store-catalog.json").read_text(encoding="utf-8"))
    avatar_catalog = None
    if args.publish_avatar_catalog:
        avatar_catalog = json.loads((docs / "avatar-catalog.json").read_text(encoding="utf-8"))
    if args.dry_run:
        mode = "create missing and update pricing" if args.apply_pricing else "create missing only"
        print(f"{len(listings)} listings prepared for {args.project} ({mode}).")
        if avatar_catalog is not None:
            print(f"{len(avatar_catalog['avatars'])} definitions prepared for avatarCatalog/current.")
        return
    access_token = os.environ.get("STORE_FIRESTORE_ACCESS_TOKEN")
    if not access_token:
        parser.error("Set STORE_FIRESTORE_ACCESS_TOKEN to an administrator OAuth access token.")
    base_url = (
        "https://firestore.googleapis.com/v1/projects/"
        f"{quote(args.project, safe='')}/databases/(default)/documents"
    )
    headers = {"Authorization": f"Bearer {access_token}", "Content-Type": "application/json"}
    if avatar_catalog is not None:
        fields = {
            "schemaVersion": firestore_field(1),
            "catalogJson": firestore_field(json.dumps(avatar_catalog, ensure_ascii=False)),
        }
        query = urlencode([("updateMask.fieldPaths", key) for key in fields])
        request = Request(
            f"{base_url}/avatarCatalog/current?{query}",
            data=json.dumps({"fields": fields}).encode("utf-8"),
            headers=headers,
            method="PATCH",
        )
        try:
            with urlopen(request, timeout=20):
                print("Published avatarCatalog/current")
        except HTTPError as error:
            raise SystemExit(f"Firestore returned HTTP {error.code} for avatarCatalog/current.") from None

    store_url = f"{base_url}/storeItems"
    pricing_fields = ("price", "rarity", "sortOrder")
    for listing in listings:
        item_id = listing["id"]
        fields = {key: firestore_field(value) for key, value in listing.items() if key != "id"}
        request = Request(
            f"{store_url}?{urlencode({'documentId': item_id})}",
            data=json.dumps({"fields": fields}).encode("utf-8"),
            headers=headers,
            method="POST",
        )
        try:
            with urlopen(request, timeout=20):
                print(f"Created {item_id}")
        except HTTPError as error:
            if error.code != 409:
                raise SystemExit(f"Firestore returned HTTP {error.code} for {item_id}.") from None
            if not args.apply_pricing:
                print(f"Kept existing {item_id}")
                continue

            update_fields = {key: firestore_field(listing[key]) for key in pricing_fields}
            query = [("updateMask.fieldPaths", key) for key in pricing_fields]
            query.append(("currentDocument.exists", "true"))
            update = Request(
                f"{store_url}/{quote(item_id, safe='')}?{urlencode(query)}",
                data=json.dumps({"fields": update_fields}).encode("utf-8"),
                headers=headers,
                method="PATCH",
            )
            try:
                with urlopen(update, timeout=20):
                    print(f"Updated pricing for {item_id}")
            except HTTPError as update_error:
                raise SystemExit(
                    f"Firestore returned HTTP {update_error.code} while updating {item_id}."
                ) from None


if __name__ == "__main__":
    main()
