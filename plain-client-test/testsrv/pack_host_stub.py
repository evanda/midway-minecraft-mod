"""A stand-in for GitHub's release downloads, for tools/plain_client_test.sh.

Serves the folder given under /files/ and answers /releases/download/<path> with a redirect to /files/<path>, the way
GitHub sends release downloads on to its file storage. Every request is logged to stdout, so the test can see what the
server and the game fetched. Usage: python3 -I pack_host_stub.py <folder> <port>
"""
import http.server
import os
import sys

root, port = sys.argv[1], int(sys.argv[2])


class Handler(http.server.SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=root, **kwargs)

    def do_GET(self):
        if self.path.startswith("/releases/download/"):
            self.send_response(302)
            self.send_header("Location", "/files/" + self.path[len("/releases/download/"):])
            self.end_headers()
            return
        if self.path.startswith("/files/"):
            self.path = self.path[len("/files"):]
            return super().do_GET()
        self.send_error(404)

    def log_message(self, fmt, *args):
        sys.stdout.write("%s %s\n" % (self.address_string(), fmt % args))
        sys.stdout.flush()


http.server.ThreadingHTTPServer(("127.0.0.1", port), Handler).serve_forever()
