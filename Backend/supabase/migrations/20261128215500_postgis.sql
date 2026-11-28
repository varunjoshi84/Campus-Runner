-- Enable PostGIS extension on Supabase
CREATE EXTENSION IF NOT EXISTS postgis;

-- Add geography(Point, 4326) columns to stores and runs
ALTER TABLE stores
  ADD COLUMN IF NOT EXISTS location geography(Point, 4326);

ALTER TABLE runs
  ADD COLUMN IF NOT EXISTS location geography(Point, 4326);

-- Backfill existing rows
UPDATE stores
SET location = ST_SetSRID(ST_MakePoint(lng, lat), 4326)::geography
WHERE lat IS NOT NULL AND lng IS NOT NULL AND location IS NULL;

UPDATE runs
SET location = ST_SetSRID(ST_MakePoint(lng, lat), 4326)::geography
WHERE lat IS NOT NULL AND lng IS NOT NULL AND location IS NULL;

-- Trigger function to automatically keep geography location synced with lat/lng
CREATE OR REPLACE FUNCTION sync_geography_location()
RETURNS TRIGGER AS $$
BEGIN
  IF NEW.lat IS NOT NULL AND NEW.lng IS NOT NULL THEN
    NEW.location := ST_SetSRID(ST_MakePoint(NEW.lng, NEW.lat), 4326)::geography;
  ELSE
    NEW.location := NULL;
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_stores_sync_location ON stores;
CREATE TRIGGER trg_stores_sync_location
  BEFORE INSERT OR UPDATE OF lat, lng ON stores
  FOR EACH ROW
  EXECUTE FUNCTION sync_geography_location();

DROP TRIGGER IF EXISTS trg_runs_sync_location ON runs;
CREATE TRIGGER trg_runs_sync_location
  BEFORE INSERT OR UPDATE OF lat, lng ON runs
  FOR EACH ROW
  EXECUTE FUNCTION sync_geography_location();

-- Spatial GiST indexes for fast ST_DWithin / ST_Distance queries
CREATE INDEX IF NOT EXISTS idx_stores_location ON stores USING GIST (location);
CREATE INDEX IF NOT EXISTS idx_runs_location ON runs USING GIST (location);
