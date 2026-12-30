#!/usr/bin/env python3
"""Stands in for GitHub's releases in the emulator test: one version newer than any real one, with long notes, so the
update sheet and the Updates page can be looked at. Its download is 2 MB of
nothing that takes about 5 seconds, so its progress can be looked at; Android refuses to install it.

    tools/fake_releases.py [port]

A debug build asks the address in the system property debug.confettilab.releases instead of GitHub (TestReleases.kt).
"""
import json
import sys
import time
from http.server import BaseHTTPRequestHandler, HTTPServer

PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 8091
SIZE = 2_000_000
NOTES = """### Added

- **A made-up update** with notes long enough to scroll, to look at how they're shown.
- **Several lines**: this one goes on for a while, so that it has to wrap onto the next line and perhaps onto a third
  one after that.

### Changed

- **Smaller things**, such as `this one` and [a link](https://example.com).
- Something without a bold start, as some notes are.

### Fixed

- The first thing that was wrong.
- The second thing that was wrong, which takes a few more words to explain than the first one did.
- This is the last line of the notes.

---
<!-- build: 0000000 -->"""
RELEASE = {
    "tag_name": "v99.0.0", "draft": False, "prerelease": False, "html_url": "https://github.com/", "body": NOTES,
    "assets": [{"name": "confetti-lab-99.0.0-debug.apk", "size": SIZE, "browser_download_url": f"http://10.0.2.2:{PORT}/apk"}],
}


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/apk":
            self.send_response(200)
            self.send_header("Content-Length", str(SIZE))
            self.end_headers()
            for _ in range(50):
                self.wfile.write(bytes(SIZE // 50))
                time.sleep(0.1)
            return
        body = json.dumps(RELEASE if self.path.endswith("/latest") else [RELEASE]).encode()
        self.send_response(200)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)


HTTPServer(("", PORT), Handler).serve_forever()
