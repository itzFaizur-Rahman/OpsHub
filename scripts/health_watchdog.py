#!/usr/bin/env python3
"""
OpsHub Health Watchdog
Periodically inspects /health endpoints across User, Task, and Monitoring microservices.
Logs alerts to console if any service fails or experiences degradation.
"""

import time
import json
import urllib.request
import urllib.error
from datetime import datetime

SERVICES = {
    "User Service": "http://localhost:8081/health",
    "Task Service": "http://localhost:8082/health",
    "Monitoring Service": "http://localhost:8083/health"
}

POLL_INTERVAL_SECONDS = 10


def check_health(name, url):
    start = time.time()
    try:
        req = urllib.request.Request(url, headers={"Accept": "application/json"})
        with urllib.request.urlopen(req, timeout=3.0) as resp:
            elapsed_ms = int((time.time() - start) * 1000)
            if resp.status == 200:
                data = json.loads(resp.read().decode("utf-8"))
                return "UP", elapsed_ms, data.get("service", name)
            else:
                return "DEGRADED", elapsed_ms, f"HTTP {resp.status}"
    except urllib.error.HTTPError as e:
        elapsed_ms = int((time.time() - start) * 1000)
        return "DOWN", elapsed_ms, f"HTTP {e.code}"
    except Exception as e:
        elapsed_ms = int((time.time() - start) * 1000)
        return "DOWN", elapsed_ms, str(e)


def run_watchdog():
    print("=" * 70)
    print(" [OpsHub Watchdog] Real-Time Microservice Health Monitor")
    print(f" Polling interval: {POLL_INTERVAL_SECONDS}s. Press Ctrl+C to stop.")
    print("=" * 70)

    try:
        while True:
            timestamp = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
            print(f"\n--- Health Sweep at [{timestamp}] ---")
            
            for name, url in SERVICES.items():
                status, latency, detail = check_health(name, url)
                if status == "UP":
                    print(f"  [OK]    {name:<20} | Status: UP   | Latency: {latency:4d} ms")
                elif status == "DEGRADED":
                    print(f"  [WARN]  {name:<20} | Status: WARN | Latency: {latency:4d} ms | {detail}")
                else:
                    print(f"  [ALERT] {name:<20} | Status: DOWN | Latency: {latency:4d} ms | Error: {detail}")
                    print(f"          >>> ALERT: {name} is unreachable at {url}!")
            
            time.sleep(POLL_INTERVAL_SECONDS)
    except KeyboardInterrupt:
        print("\n[OpsHub Watchdog] Monitor stopped by user.")


if __name__ == "__main__":
    run_watchdog()
