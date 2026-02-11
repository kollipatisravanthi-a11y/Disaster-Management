#!/usr/bin/env bash
set -euo pipefail
# Start the ReliefServer with one command.
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$PROJECT_DIR"

javac backend/*.java server/*.java

echo "Starting ReliefServer on http://127.0.0.1:8000 (Ctrl+C to stop)..."
exec java -cp "$PROJECT_DIR" server.ReliefServer
