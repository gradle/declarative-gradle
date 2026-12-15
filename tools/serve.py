"""Serve the built site for local preview with caching turned off.

Usage: python serve.py <port> <site dir>

Python's plain http.server sends Last-Modified but no Cache-Control, so browsers cache
CSS by heuristic and can show new pages with an old stylesheet after a rebuild.
It also sends .md and .txt files with no charset, and browsers then read the Markdown
copies and /llms-full.txt as windows-1252, not UTF-8.
"""
import functools
import http.server
import sys


class PreviewHandler(http.server.SimpleHTTPRequestHandler):
    extensions_map = {
        **http.server.SimpleHTTPRequestHandler.extensions_map,
        ".md": "text/markdown; charset=utf-8",
        ".txt": "text/plain; charset=utf-8",
    }

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()


if __name__ == "__main__":
    port, directory = int(sys.argv[1]), sys.argv[2]
    handler = functools.partial(PreviewHandler, directory=directory)
    http.server.ThreadingHTTPServer(("127.0.0.1", port), handler).serve_forever()
