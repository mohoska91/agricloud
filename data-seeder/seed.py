#!/usr/bin/env python3
import requests
import random
import time
import os
import sys
from datetime import datetime, timezone

# Configuration from environment variables
API_URL = os.getenv('API_URL', 'http://api:8080/api/sensors/metrics')
SEED_INTERVAL = int(os.getenv('SEED_INTERVAL', '5'))  # seconds
SENSOR_COUNT = int(os.getenv('SENSOR_COUNT', '10'))
MAX_REQUESTS = int(os.getenv('MAX_REQUESTS', '0'))  # 0 = infinite

# Generate sensor IDs
SENSORS = [f"sensor-{str(i).zfill(3)}" for i in range(1, SENSOR_COUNT + 1)]

# Metric types with realistic ranges
METRICS = {
    'temperature': (15.0, 35.0),  # Celsius
    'humidity': (30.0, 90.0),     # Percentage
    'soil_moisture': (20.0, 80.0), # Percentage
    'light_intensity': (0.0, 100000.0),  # Lux
    'ph_level': (5.5, 7.5)        # pH
}

def generate_metric_data():
    """Generate random sensor metric data"""
    sensor_id = random.choice(SENSORS)
    metric_type = random.choice(list(METRICS.keys()))
    min_val, max_val = METRICS[metric_type]
    value = round(random.uniform(min_val, max_val), 2)
    timestamp = datetime.now(timezone.utc).isoformat().replace('+00:00', 'Z')

    return {
        "sensorId": sensor_id,
        "metricType": metric_type,
        "value": value,
        "timestamp": timestamp
    }

def send_metric(data):
    """Send metric data to the API"""
    try:
        response = requests.post(API_URL, json=data, timeout=10)
        response.raise_for_status()
        print(f"✓ Sent: {data['sensorId']} | {data['metricType']} = {data['value']}")
        return True
    except requests.exceptions.RequestException as e:
        print(f"✗ Error sending metric: {e}", file=sys.stderr)
        return False

def wait_for_api():
    """Wait for API to become available"""
    print(f"Waiting for API at {API_URL}...")
    max_retries = 30
    for i in range(max_retries):
        try:
            # Try to reach the API root
            health_url = API_URL.rsplit('/api/', 1)[0] + '/actuator/health'
            response = requests.get(health_url, timeout=5)
            if response.status_code < 500:
                print("API is ready!")
                return True
        except requests.exceptions.RequestException:
            pass

        print(f"Attempt {i+1}/{max_retries}: API not ready, waiting...")
        time.sleep(2)

    print("API did not become ready in time", file=sys.stderr)
    return False

def main():
    print("=" * 60)
    print("AgriCloud Sensor Data Seeder")
    print("=" * 60)
    print(f"API URL: {API_URL}")
    print(f"Sensor Count: {SENSOR_COUNT}")
    print(f"Interval: {SEED_INTERVAL}s")
    print(f"Max Requests: {'Unlimited' if MAX_REQUESTS == 0 else MAX_REQUESTS}")
    print("=" * 60)

    # Wait for API to be ready
    if not wait_for_api():
        sys.exit(1)

    # Start seeding data
    request_count = 0
    success_count = 0

    try:
        while True:
            data = generate_metric_data()
            if send_metric(data):
                success_count += 1

            request_count += 1

            # Check if we've reached the maximum number of requests
            if MAX_REQUESTS > 0 and request_count >= MAX_REQUESTS:
                print(f"\nReached maximum of {MAX_REQUESTS} requests")
                break

            # Wait before sending next metric
            time.sleep(SEED_INTERVAL)

    except KeyboardInterrupt:
        print("\n\nSeeding interrupted by user")
    finally:
        print(f"\nTotal requests sent: {request_count}")
        print(f"Successful: {success_count}")
        print(f"Failed: {request_count - success_count}")

if __name__ == "__main__":
    main()
