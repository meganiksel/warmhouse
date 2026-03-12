CREATE DATABASE devices;

\c devices;

CREATE TABLE IF NOT EXISTS device_types (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    protocol VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS devices (
    id SERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type_id INTEGER REFERENCES device_types(id),
    house_id INTEGER NOT NULL,
    serial_number VARCHAR(100) UNIQUE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'offline',
    location VARCHAR(100) NOT NULL,
    last_updated TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_devices_type_id ON devices(type_id);
CREATE INDEX IF NOT EXISTS idx_devices_house_id ON devices(house_id);
CREATE INDEX IF NOT EXISTS idx_devices_status ON devices(status);

INSERT INTO device_types (name, description, protocol) VALUES
    ('thermostat', 'Temperature control device', 'mqtt'),
    ('light_switch', 'Light control module', 'zigbee'),
    ('gate_controller', 'Automatic gate controller', 'wifi'),
    ('camera', 'Surveillance camera', 'rtsp')
ON CONFLICT DO NOTHING;
