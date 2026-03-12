import express, { Request, Response } from "express";
import { Pool } from "pg";

const app = express();
app.use(express.json());

const PORT = process.env.PORT || 8082;
const DATABASE_URL =
  process.env.DATABASE_URL ||
  "postgres://postgres:postgres@localhost:5432/telemetry";

const pool = new Pool({ connectionString: DATABASE_URL });

// GET /health
app.get("/health", (_req: Request, res: Response) => {
  res.json({ status: "ok" });
});

// POST /api/v1/telemetry
app.post("/api/v1/telemetry", async (req: Request, res: Response) => {
  try {
    const { device_id, value, unit } = req.body;

    if (
      device_id === undefined ||
      device_id === null ||
      value === undefined ||
      value === null ||
      !unit ||
      typeof unit !== "string"
    ) {
      res.status(400).json({
        error: "Missing or invalid fields. Required: device_id (number), value (number), unit (string)",
      });
      return;
    }

    const deviceId = Number(device_id);
    const numValue = Number(value);

    if (Number.isNaN(deviceId) || Number.isNaN(numValue)) {
      res.status(400).json({
        error: "device_id and value must be valid numbers",
      });
      return;
    }

    const result = await pool.query(
      `INSERT INTO telemetry_data (device_id, value, unit)
       VALUES ($1, $2, $3)
       RETURNING id, device_id, value, unit, timestamp`,
      [deviceId, numValue, unit]
    );

    const record = result.rows[0];
    res.status(201).json({
      id: record.id,
      device_id: record.device_id,
      value: record.value,
      unit: record.unit,
      timestamp: record.timestamp,
    });
  } catch (err) {
    console.error("POST /api/v1/telemetry error:", err);
    res.status(500).json({
      error: err instanceof Error ? err.message : "Internal server error",
    });
  }
});

// GET /api/v1/telemetry
app.get("/api/v1/telemetry", async (req: Request, res: Response) => {
  try {
    const limit = Math.min(
      Math.max(parseInt(req.query.limit as string, 10) || 100, 1),
      1000
    );

    const result = await pool.query(
      `SELECT id, device_id, value, unit, timestamp
       FROM telemetry_data
       ORDER BY timestamp DESC
       LIMIT $1`,
      [limit]
    );

    res.json(result.rows);
  } catch (err) {
    console.error("GET /api/v1/telemetry error:", err);
    res.status(500).json({
      error: err instanceof Error ? err.message : "Internal server error",
    });
  }
});

// GET /api/v1/telemetry/:device_id
app.get("/api/v1/telemetry/:device_id", async (req: Request, res: Response) => {
  try {
    const deviceId = parseInt(req.params.device_id, 10);
    if (Number.isNaN(deviceId)) {
      res.status(400).json({ error: "device_id must be a valid number" });
      return;
    }

    const limit = Math.min(
      Math.max(parseInt(req.query.limit as string, 10) || 100, 1),
      1000
    );

    const result = await pool.query(
      `SELECT id, device_id, value, unit, timestamp
       FROM telemetry_data
       WHERE device_id = $1
       ORDER BY timestamp DESC
       LIMIT $2`,
      [deviceId, limit]
    );

    res.json(result.rows);
  } catch (err) {
    console.error("GET /api/v1/telemetry/:device_id error:", err);
    res.status(500).json({
      error: err instanceof Error ? err.message : "Internal server error",
    });
  }
});

app.listen(PORT, () => {
  console.log(`Telemetry service listening on port ${PORT}`);
});
