#!/usr/bin/env python3
r"""
Dependency-free reproduction of an MP4 upload to the sourcing service. It reads
`sourcingservice.video.baseUrl` and `sourcingservice.video.token` from
`~/conf/sourcingservice.properties` and streams the file without loading it into memory:

[source, shell]
----
python3 upload_mp4.py WO_VPRO_20363164 /path/to/video.mp4
python3 upload_mp4.py WO_VPRO_20363164 /path/to/video.mp4 profile-name
----

The same with only curl (which also streams the file from disk). The response body is piped
through `cat`, because curl only shows its progress bar if the response doesn't go to the terminal:

[source, shell]
----
props=~/conf/sourcingservice.properties
base_url=$(sed -n 's/^[[:space:]]*sourcingservice\.video\.baseUrl[[:space:]]*=[[:space:]]*//p' $props | sed 's#/*[[:space:]]*$##')
token=$(sed -n 's/^[[:space:]]*sourcingservice\.video\.token[[:space:]]*=[[:space:]]*//p' $props | sed 's/[[:space:]]*$//')
set -o pipefail
curl --fail-with-body --progress-bar --include \
  -H "Authorization: Bearer $token" \
  -F "file=@/path/to/video.mp4;type=video/mp4" \
  -F "profile=profile-name" \
  "$base_url/api/ingest/WO_VPRO_20363164/upload" | cat
----

Leave out the `profile` line to upload without a profile. `--include` prints the response headers
(this script only does that on errors), and `--fail-with-body` makes curl exit non-zero on a 4xx/5xx
response, like this script.
"""
import http.client
import os
import sys
import threading
import time
import uuid
from urllib.parse import quote, urlsplit


def main():
    mid, video = sys.argv[1:3]
    profile = sys.argv[3] if len(sys.argv) > 3 else None
    properties = {}
    with open(os.path.expanduser("~/conf/sourcingservice.properties"), encoding="utf-8") as source:
        for line in source:
            if "=" in line and not line.lstrip().startswith(("#", "!")):
                key, value = line.split("=", 1)
                properties[key.strip()] = value.strip()
    try:
        base_url = properties["sourcingservice.video.baseUrl"].rstrip("/")
        token = properties["sourcingservice.video.token"]
    except KeyError as error:
        sys.exit(f"Missing {error.args[0]} in ~/conf/sourcingservice.properties")
    url, boundary = urlsplit(f"{base_url}/api/ingest/{quote(mid, safe='')}/upload"), uuid.uuid4().hex
    head = (f"--{boundary}\r\nContent-Disposition: form-data; name=\"file\"; filename=\"{os.path.basename(video)}\"\r\nContent-Type: video/mp4\r\n\r\n").encode()
    profile_part = (
        f"\r\n--{boundary}\r\nContent-Disposition: form-data; name=\"profile\"\r\n\r\n{profile}"
    ).encode() if profile is not None else b""
    tail = f"\r\n--{boundary}--\r\n".encode()
    file_size = os.path.getsize(video)
    connection = (http.client.HTTPSConnection if url.scheme == "https" else http.client.HTTPConnection)(url.hostname, url.port)
    connection.putrequest("POST", url.path)
    connection.putheader("Authorization", "Bearer " + token)
    connection.putheader("Content-Type", f"multipart/form-data; boundary={boundary}")
    connection.putheader("Content-Length", str(len(head) + file_size + len(profile_part) + len(tail)))
    connection.endheaders()
    started = time.monotonic()
    connection.send(head)
    uploaded = 0
    with open(video, "rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            connection.send(chunk)
            uploaded += len(chunk)
            elapsed = time.monotonic() - started
            print(f"\rUploaded {uploaded / 1048576:.1f}/{file_size / 1048576:.1f} MiB ({uploaded / file_size:.0%}, {elapsed:.0f}s, {uploaded / 1048576 / max(elapsed, 0.001):.1f} MiB/s)", end="", flush=True)
    print()
    connection.send(profile_part)
    connection.send(tail)
    sent = time.monotonic()
    print(f"Request sent in {sent - started:.1f}s, waiting for response")
    responded = threading.Event()

    def show_waiting():
        while not responded.wait(1):
            print(f"\rWaiting {time.monotonic() - sent:.0f}s", end="", flush=True)

    threading.Thread(target=show_waiting, daemon=True).start()
    try:
        response = connection.getresponse()
    finally:
        responded.set()
    print(f"\rResponse after waiting {time.monotonic() - sent:.1f}s (total {time.monotonic() - started:.1f}s)")
    body = response.read().decode(errors="replace")
    if 400 <= response.status < 600:
        print("Response headers:")
        for name, value in response.getheaders():
            print(f"{name}: {value}")
    print(response.status, response.reason, body)
    sys.exit(not 200 <= response.status < 300)


if __name__ == "__main__":
    main()
