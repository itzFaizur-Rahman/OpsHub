#!/usr/bin/env python3
"""
OpsHub Statistical Anomaly Detector
Fetches response-time readings from Monitoring Service, computes mean and standard deviation,
and detects latency spikes greater than 2 standard deviations above the mean (mu + 2*sigma).
"""

import json
import math
import sys
import urllib.request
import urllib.error
from datetime import datetime

MONITORING_SERVICE_URL = "http://localhost:8083"


def fetch_metrics(service_name, limit=50):
    url = f"{MONITORING_SERVICE_URL}/metrics/{service_name}?limit={limit}"
    req = urllib.request.Request(url, headers={"Accept": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=5.0) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.URLError as e:
        print(f"[ERROR] Could not connect to Monitoring Service at {url}: {e}")
        return []


def analyze_service_metrics(service_name, limit=50):
    print(f"\n=======================================================")
    print(f" Anomaly Analysis for Target: {service_name.upper()} (Last {limit} samples)")
    print(f"=======================================================")

    metrics = fetch_metrics(service_name, limit)
    if not metrics:
        print(" [WARN] No metrics returned or service unavailable.")
        return

    latencies = [m["responseTimeMs"] for m in metrics]
    n = len(latencies)

    if n < 3:
        print(f" [INFO] Insufficient sample size ({n} records). Need at least 3 records for statistical anomaly detection.")
        return

    # Calculate Mean (mu)
    mean = sum(latencies) / n

    # Calculate Sample Standard Deviation (sigma)
    variance = sum((x - mean) ** 2 for x in latencies) / (n - 1)
    std_dev = math.sqrt(variance)

    # Threshold: 2 Standard Deviations above Mean
    threshold = mean + (2.0 * std_dev)

    print(f" Sample Count (N)        : {n}")
    print(f" Mean Response Time (mu)  : {mean:.2f} ms")
    print(f" Std Deviation (sigma)   : {std_dev:.2f} ms")
    print(f" Anomaly Threshold (mu+2s): {threshold:.2f} ms")
    print("-" * 55)

    anomalies = []
    for m in metrics:
        if m["responseTimeMs"] > threshold:
            anomalies.append(m)

    if anomalies:
        print(f" [!] DETECTED {len(anomalies)} STATISTICAL ANOMALIES (> 2 standard deviations):")
        print(f" {'Timestamp':<25} {'Latency (ms)':<15} {'Deviation':<12} {'Status'}")
        print(f" {'-'*25} {'-'*15} {'-'*12} {'-'*8}")
        for anom in anomalies:
            diff_from_mean = anom["responseTimeMs"] - mean
            sigmas = diff_from_mean / std_dev if std_dev > 0 else 0
            ts = anom.get("timestamp", "N/A")
            print(f" {ts:<25} {anom['responseTimeMs']:<15} {sigmas:+.2f} sigma   {anom['status']}")
    else:
        print(" [OK] No latency anomalies detected. All response times within normal bounds (mu +/- 2 sigma).")


def main():
    print("=" * 60)
    print(" OpsHub Statistical Latency Anomaly Detector")
    print(" Algorithm: 2-Sigma Outlier Detection (mu + 2*sigma)")
    print("=" * 60)

    target_services = ["user-service", "task-service"]
    for svc in target_services:
        analyze_service_metrics(svc, limit=50)

    print("\n" + "=" * 60)
    print(" Analysis Complete.")
    print("=" * 60)


if __name__ == "__main__":
    main()
