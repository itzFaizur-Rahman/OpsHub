#!/usr/bin/env python3
"""
OpsHub Seed Script
Automates populating User Service and Task Service with realistic sample data via REST APIs.
"""

import json
import time
import urllib.request
import urllib.error

USER_SERVICE_URL = "http://localhost:8081"
TASK_SERVICE_URL = "http://localhost:8082"

SAMPLE_USERS = [
    {"name": "Sarah Connor", "email": "sarah.connor@opshub.io", "role": "MANAGER"},
    {"name": "Alex Rivera", "email": "alex.rivera@opshub.io", "role": "DEVELOPER"},
    {"name": "David Kim", "email": "david.kim@opshub.io", "role": "DEVELOPER"},
    {"name": "Elena Rostova", "email": "elena.rostova@opshub.io", "role": "QA"},
]

SAMPLE_TASKS = [
    {
        "title": "Fix Race Condition in Payment Gateway",
        "description": "Double deduction observed under high concurrent transaction load.",
        "taskType": "BUG",
        "severity": "CRITICAL",
        "stepsToReproduce": "1. Dispatch 100 parallel checkout requests.\n2. Verify ledger balance.",
        "user_index": 1,
        "notificationChannel": "EMAIL"
    },
    {
        "title": "Implement JWT Refresh Token Rotation",
        "description": "Enhance security by issuing single-use refresh tokens with 7-day TTL.",
        "taskType": "FEATURE",
        "storyPoints": 8,
        "targetRelease": "v2.2.0",
        "user_index": 2,
        "notificationChannel": "CONSOLE"
    },
    {
        "title": "Automated End-to-End Cypress Suite",
        "description": "Setup CI pipeline step for end-to-end smoke testing across core user journeys.",
        "taskType": "FEATURE",
        "storyPoints": 5,
        "targetRelease": "v2.1.0",
        "user_index": 3,
        "notificationChannel": "CONSOLE"
    },
    {
        "title": "Database Connection Leak in Background Jobs",
        "description": "Quartz worker threads fail to release HikariCP pool connections on timeout.",
        "taskType": "BUG",
        "severity": "HIGH",
        "stepsToReproduce": "1. Schedule 50 batch import jobs.\n2. Check active connection count.",
        "user_index": 1,
        "notificationChannel": "EMAIL"
    },
    {
        "title": "Add Real-time Webhook Dispatcher",
        "description": "Send event payloads on task lifecycle events to registered third-party webhooks.",
        "taskType": "FEATURE",
        "storyPoints": 13,
        "targetRelease": "v3.0.0",
        "user_index": 0,
        "notificationChannel": "CONSOLE"
    }
]


def post_json(url, data):
    req = urllib.request.Request(
        url,
        data=json.dumps(data).encode("utf-8"),
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode("utf-8"))


def get_json(url):
    req = urllib.request.Request(url, headers={"Accept": "application/json"})
    with urllib.request.urlopen(req) as resp:
        return json.loads(resp.read().decode("utf-8"))


def seed():
    print("=" * 60)
    print(" [OpsHub Seeder] Populating Microservices via REST API")
    print("=" * 60)

    # 1. Seed Users
    print("\n>>> Seeding Users into User Service (:8081)...")
    created_users = []
    
    # Check existing users first
    try:
        existing_users = get_json(f"{USER_SERVICE_URL}/users")
    except Exception:
        existing_users = []

    existing_by_email = {u["email"]: u for u in existing_users}

    for user_payload in SAMPLE_USERS:
        email = user_payload["email"]
        if email in existing_by_email:
            print(f" [EXISTS] User '{user_payload['name']}' ({email}) -> ID: {existing_by_email[email]['id']}")
            created_users.append(existing_by_email[email])
        else:
            try:
                created = post_json(f"{USER_SERVICE_URL}/users", user_payload)
                print(f" [CREATED] User '{created['name']}' ({created['role']}) -> ID: {created['id']}")
                created_users.append(created)
            except urllib.error.HTTPError as e:
                print(f" [ERROR] Failed to create {email}: HTTP {e.code} - {e.read().decode('utf-8')}")
            except Exception as e:
                print(f" [ERROR] Could not connect to User Service: {e}")
                return

    # 2. Seed Tasks
    print("\n>>> Seeding Polymorphic Tasks into Task Service (:8082)...")
    for task_payload in SAMPLE_TASKS:
        user_idx = task_payload.pop("user_index")
        assigned_user = created_users[user_idx] if user_idx < len(created_users) else None
        
        if assigned_user:
            task_payload["assignedUserId"] = assigned_user["id"]

        try:
            created_task = post_json(f"{TASK_SERVICE_URL}/tasks", task_payload)
            task_type = created_task.get("taskType")
            task_id = created_task.get("id")
            title = created_task.get("title")
            user_id = created_task.get("assignedUserId")
            print(f" [CREATED] [{task_type}] #{task_id}: '{title}' assigned to User #{user_id}")
        except urllib.error.HTTPError as e:
            print(f" [ERROR] Failed to create task '{task_payload.get('title')}': HTTP {e.code} - {e.read().decode('utf-8')}")
        except Exception as e:
            print(f" [ERROR] Could not connect to Task Service: {e}")

    print("\n" + "=" * 60)
    print(" [OpsHub Seeder] Seeding Completed Successfully!")
    print("=" * 60)


if __name__ == "__main__":
    seed()
