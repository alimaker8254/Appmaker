import json
import os
import time
import urllib.error
import urllib.parse
import urllib.request

TOKEN = os.environ["BOT_TOKEN"]
API = f"https://api.telegram.org/bot{TOKEN}/"


def telegram(method, data=None, timeout=65):
    payload = urllib.parse.urlencode(data or {}).encode()
    request = urllib.request.Request(API + method, data=payload)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            result = json.loads(response.read().decode())
    except urllib.error.HTTPError as exc:
        body = exc.read().decode(errors="replace")
        raise RuntimeError(f"Telegram API HTTP {exc.code}: {body}") from exc
    if not result.get("ok"):
        raise RuntimeError(f"Telegram API error: {result}")
    return result["result"]


def main():
    me = telegram("getMe")
    print(f"Bot @{me.get('username')} is running.", flush=True)
    offset = None

    while True:
        try:
            params = {"timeout": 50, "allowed_updates": json.dumps(["message"])}
            if offset is not None:
                params["offset"] = offset
            updates = telegram("getUpdates", params, timeout=65)

            for update in updates:
                offset = update["update_id"] + 1
                message = update.get("message")
                if not message or message.get("from", {}).get("is_bot"):
                    continue
                chat_id = message["chat"]["id"]
                message_id = message["message_id"]
                try:
                    telegram("copyMessage", {
                        "chat_id": chat_id,
                        "from_chat_id": chat_id,
                        "message_id": message_id,
                    })
                except Exception as exc:
                    # Some Telegram service messages cannot be copied.
                    print(f"Could not echo message {message_id}: {exc}", flush=True)

        except Exception as exc:
            print(f"Polling error: {exc}; retrying in 5 seconds.", flush=True)
            time.sleep(5)


if __name__ == "__main__":
    main()
