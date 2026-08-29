#!/bin/bash

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "================================================"
echo "  ProManage Task Scheduling System"
echo "================================================"

# ── Step 1: Kill anything on ports 8000 and 8080 ──
echo ""
echo "[1/3] Freeing ports 8000 and 8080..."
fuser -k 8000/tcp 2>/dev/null && echo "  → Port 8000 cleared" || echo "  → Port 8000 already free"
fuser -k 8080/tcp 2>/dev/null && echo "  → Port 8080 cleared" || echo "  → Port 8080 already free"
sleep 1

# ── Step 2: Start Python ML server in background ──
echo ""
echo "[2/3] Starting Python AI server on port 8000..."
cd "$PROJECT_DIR/project_scheduler_ai/project_scheduler_ai/app"
source ../venv/bin/activate
uvicorn main:app --port 8000 &> /tmp/python_ml.log &
PYTHON_PID=$!
echo "  → Python server started (PID: $PYTHON_PID)"
echo "  → Logs: /tmp/python_ml.log"
sleep 3

# Check Python server is up
if ! curl -s http://localhost:8000/docs > /dev/null 2>&1; then
    echo "  ⚠ Warning: Python server may not be ready yet. Check /tmp/python_ml.log if issues arise."
fi

# ── Step 3: Start Java app in foreground ──
echo ""
echo "[3/3] Starting Java web app on port 8080..."
echo "  → Open browser at: http://localhost:8080"
echo "  → Press Ctrl+C to stop everything"
echo ""

cd "$PROJECT_DIR/TaskSchedulingSystem"

# Kill Python server when Java app exits
trap "echo ''; echo 'Shutting down Python server...'; kill $PYTHON_PID 2>/dev/null; echo 'Done.'" EXIT

java -jar target/task-scheduling-system-1.0.0.jar
