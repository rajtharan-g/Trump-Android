"""Generate the four RTDB queue pairs. Run with --write after changing this policy."""
import argparse
import json
from pathlib import Path

RULES = Path(__file__).resolve().parents[1] / "database.rules.json"
CODE = "matches(/^[A-Z0-9]{4,8}$/)"


def queue_rules():
    queues = {".read": "auth != null"}
    for suffix in ("3", "5", "TEAM_3", "TEAM_5"):
        rounds = suffix[-1]
        mode = "'TEAM'" if suffix.startswith("TEAM") else "null"
        listing = "openRooms_" + suffix

        def eligible(code):
            room = f"root.child('rooms').child({code})"
            return " && ".join([
                f"{room}.child('isPublicMatchmaking').val() == true",
                f"{room}.child('status').val() == 'WAITING'",
                f"{room}.child('totalRounds').val() == {rounds}",
                f"{room}.child('quickMode').val() == {mode}",
                f"{room}.child('createdAtMs').val() >= now - 300000",
                f"{room}.child('createdAtMs').val() <= now + 60000",
                f"{room}.child('expiresAtMs').val() > now",
            ])

        def removable(code):
            # Fourth player clears a full table. RTDB rules cannot count children.
            return (f"root.child('rooms').child({code}).child('members').child(auth.uid).exists()"
                    f" || !({eligible(code)})")

        def hosted(code):
            return f"root.child('rooms').child({code}).child('hostUid').val() == auth.uid"

        # Preserve compare-and-clear transactions that return the unchanged scalar.
        unchanged = "newData.val() == data.val()"
        created = "root.child('rooms').child($roomCode).child('createdAtMs').val()"
        queues[listing] = {
            ".indexOn": [".value"],
            "$roomCode": {
                ".write": (f"auth != null && $roomCode.{CODE} && ({unchanged}"
                           f" || (!newData.exists() && ({removable('$roomCode')}))"
                           f" || (newData.exists() && {hosted('$roomCode')} && {eligible('$roomCode')}"
                           f" && newData.val() == {created}))"),
                ".validate": "newData.isNumber()",
            },
        }

        # Older clients promote an already indexed candidate before checking freshness.
        # Only an empty pointer may be claimed. The index must be in this same queue.
        indexed = f"root.child('rooms/_matchmaking/{listing}').child(newData.val()).isNumber()"
        queues["openRoomCode_" + suffix] = {
            ".write": (f"auth != null && ({unchanged}"
                       f" || (!newData.exists() && data.isString() && ({removable('data.val()')}))"
                       f" || (!data.exists() && newData.isString() && newData.val().{CODE}"
                       f" && ({indexed} || ({hosted('newData.val()')} && {eligible('newData.val()')}))))"),
            ".validate": f"newData.isString() && newData.val().{CODE}",
        }
    return queues


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true")
    args = parser.parse_args()
    source = RULES.read_text()
    expected = queue_rules()
    if args.write:
        start = source.index('      "_matchmaking": {')
        end = source.index('\n      },', start) + len('\n      }')
        block = json.dumps(expected, indent=2).replace('\n', '\n      ')
        source = source[:start] + '      "_matchmaking": ' + block + source[end:]
        json.loads(source)
        RULES.write_text(source)
    if json.loads(source)["rules"]["rooms"]["_matchmaking"] != expected:
        raise SystemExit("Queue policy drift. Review and regenerate with --write.")
    print("All four matchmaking queues match the policy.")
