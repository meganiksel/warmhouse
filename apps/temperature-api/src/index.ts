import express, { Request, Response } from "express";

const LOCATION_TO_SENSOR: Record<string, string> = {
  "Living Room": "1",
  "Bedroom": "2",
  "Kitchen": "3",
};

const SENSOR_TO_LOCATION: Record<string, string> = {
  "1": "Living Room",
  "2": "Bedroom",
  "3": "Kitchen",
};

interface TemperatureResponse {
  value: number;
  unit: string;
  timestamp: string;
  location: string;
  status: string;
  sensor_id: string;
  sensor_type: string;
  description: string;
}

function resolveLocationAndSensor(location?: string, sensorId?: string): { location: string; sensorId: string } {
  if (location) {
    const sensorIdResolved = LOCATION_TO_SENSOR[location] ?? "0";
    const locationResolved = sensorIdResolved === "0" ? "Unknown" : location;
    return { location: locationResolved, sensorId: sensorIdResolved };
  }
  if (sensorId) {
    const locationResolved = SENSOR_TO_LOCATION[sensorId] ?? "Unknown";
    const sensorIdResolved = locationResolved === "Unknown" ? "0" : sensorId;
    return { location: locationResolved, sensorId: sensorIdResolved };
  }
  return { location: "Unknown", sensorId: "0" };
}

function randomTemperature(): number {
  return Math.round((18 + Math.random() * 10) * 10) / 10;
}

function formatTimestamp(): string {
  return new Date().toISOString();
}

function buildResponse(location: string, sensorId: string): TemperatureResponse {
  const value = randomTemperature();
  const description = `Temperature sensor in ${location}`;
  return {
    value,
    unit: "°C",
    timestamp: formatTimestamp(),
    location,
    status: "active",
    sensor_id: sensorId,
    sensor_type: "temperature",
    description,
  };
}

const app = express();
const PORT = 8081;

// GET /temperature?location=X
app.get("/temperature", (req: Request, res: Response) => {
  const location = req.query.location;
  if (location === undefined || location === "") {
    res.status(400).json({ error: "location query parameter is required" });
    return;
  }
  const { location: resolvedLocation, sensorId } = resolveLocationAndSensor(
    String(location).trim(),
    undefined
  );
  res.json(buildResponse(resolvedLocation, sensorId));
});

// GET /temperature/:sensorId
app.get("/temperature/:sensorId", (req: Request, res: Response) => {
  const { sensorId } = req.params;
  const { location, sensorId: resolvedSensorId } = resolveLocationAndSensor(
    undefined,
    sensorId
  );
  res.json(buildResponse(location, resolvedSensorId));
});

app.listen(PORT, () => {
  console.log(`Temperature API listening on port ${PORT}`);
});
