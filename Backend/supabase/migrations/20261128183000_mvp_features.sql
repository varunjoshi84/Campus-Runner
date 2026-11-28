-- Migration: Campus Runner MVP features (Buy For Me, Runner Availability, Atomic Acceptance, Tracking, Payment, Notifications)
-- Preserves all existing data and keeps backward compatibility with existing endpoints/tests.

-- 1. Users: optional profile photo
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url TEXT;

-- 2. Stores: Google Places deduplication & address
ALTER TABLE stores ADD COLUMN IF NOT EXISTS place_id TEXT;
ALTER TABLE stores ADD COLUMN IF NOT EXISTS address TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS idx_stores_place_id ON stores (place_id) WHERE place_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS idx_stores_name_unique ON stores (name);

-- Seed LPU Campus Stores (centered around LPU Phagwara: 31.2554, 75.7049)
INSERT INTO stores (name, category, lat, lng, address) VALUES
  ('UniMall Level 1', 'UniMall', 31.2548, 75.7038, 'UniMall Ground Floor, LPU'),
  ('UniMall Level 2', 'UniMall', 31.2549, 75.7039, 'UniMall 2nd Floor, LPU'),
  ('UniMall Level 3', 'UniMall', 31.2550, 75.7040, 'UniMall 3rd Floor, LPU'),
  ('UniMall Level 4', 'UniMall', 31.2551, 75.7041, 'UniMall 4th Floor, LPU'),
  ('UniMall Level 5', 'UniMall', 31.2552, 75.7042, 'UniMall 5th Floor, LPU'),
  ('Block 25 Canteen', 'Canteen', 31.2535, 75.7025, 'Block 25, LPU'),
  ('Block 26 Canteen', 'Canteen', 31.2540, 75.7030, 'Block 26, LPU'),
  ('Block 27 Canteen', 'Canteen', 31.2543, 75.7034, 'Block 27, LPU'),
  ('Block 28 Canteen', 'Canteen', 31.2546, 75.7037, 'Block 28, LPU'),
  ('Block 33 Canteen', 'Canteen', 31.2556, 75.7052, 'Block 33, LPU'),
  ('Block 34 Canteen', 'Canteen', 31.2560, 75.7056, 'Block 34, LPU'),
  ('Block 36 Canteen', 'Canteen', 31.2564, 75.7060, 'Block 36, LPU'),
  ('Block 37 Canteen', 'Canteen', 31.2568, 75.7064, 'Block 37, LPU'),
  ('Block 38 Canteen', 'Canteen', 31.2572, 75.7068, 'Block 38, LPU'),
  ('Block 25 Tuck Shop', 'Tuck Shop', 31.2536, 75.7026, 'Near Block 25, LPU'),
  ('Block 26 Tuck Shop', 'Tuck Shop', 31.2541, 75.7031, 'Near Block 26, LPU'),
  ('Block 27 Tuck Shop', 'Tuck Shop', 31.2544, 75.7035, 'Near Block 27, LPU'),
  ('Block 28 Tuck Shop', 'Tuck Shop', 31.2547, 75.7038, 'Near Block 28, LPU'),
  ('Block 33 Tuck Shop', 'Tuck Shop', 31.2557, 75.7053, 'Near Block 33, LPU'),
  ('Block 34 Tuck Shop', 'Tuck Shop', 31.2561, 75.7057, 'Near Block 34, LPU'),
  ('Block 36 Tuck Shop', 'Tuck Shop', 31.2565, 75.7061, 'Near Block 36, LPU'),
  ('Block 38 Tuck Shop', 'Tuck Shop', 31.2573, 75.7069, 'Near Block 38, LPU'),
  ('BH1 Food Court', 'Food Court', 31.2582, 75.7082, 'Boys Hostel 1, LPU'),
  ('N.K Food Court', 'Food Court', 31.2576, 75.7074, 'Near BH1-BH2 Road, LPU'),
  ('Kittchen Ette', 'Food Court', 31.2566, 75.7048, 'Campus Central, LPU'),
  ('Apartment Food Court', 'Food Court', 31.2590, 75.7092, 'Campus Apartments, LPU'),
  ('C.C Food Court', 'Food Court', 31.2553, 75.7045, 'Campus Center, LPU'),
  ('34 Block Food Court', 'Food Court', 31.2562, 75.7058, 'Block 34 Plaza, LPU'),
  ('UniHospital Pharmacy', 'Pharmacy', 31.2528, 75.7018, 'UniHospital, LPU'),
  ('Campus Stationery Hub', 'Stationery', 31.2550, 75.7044, 'UniMall Block, LPU')
ON CONFLICT (name) DO NOTHING;

-- 3. Runs: live heartbeat & availability
ALTER TABLE runs ADD COLUMN IF NOT EXISTS last_seen_at TIMESTAMP DEFAULT now();
ALTER TABLE runs ADD COLUMN IF NOT EXISTS is_available BOOLEAN DEFAULT true;

-- 4. Requests: Buy For Me fields, atomic runner assignment, extended lifecycle, timestamps & payment
ALTER TABLE requests ALTER COLUMN run_id DROP NOT NULL;

DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'requests_status_check'
  ) THEN
    ALTER TABLE requests DROP CONSTRAINT requests_status_check;
  END IF;
END $$;

ALTER TABLE requests ADD CONSTRAINT requests_status_check
  CHECK (status IN ('OPEN', 'ACCEPTED', 'SHOPPING', 'PURCHASED', 'BOUGHT', 'ON_THE_WAY', 'DELIVERED', 'CANCELLED', 'EXPIRED'));

ALTER TABLE requests ADD COLUMN IF NOT EXISTS runner_id UUID REFERENCES users(id);
ALTER TABLE requests ADD COLUMN IF NOT EXISTS shop_name TEXT;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS shop_lat DOUBLE PRECISION;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS shop_lng DOUBLE PRECISION;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS items JSONB DEFAULT '[]'::jsonb;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS estimated_cost INT DEFAULT 0 CHECK (estimated_cost >= 0);
ALTER TABLE requests ADD COLUMN IF NOT EXISTS actual_cost INT CHECK (actual_cost >= 0);
ALTER TABLE requests ADD COLUMN IF NOT EXISTS delivery_location TEXT;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS delivery_instructions TEXT;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS payment_method TEXT DEFAULT 'UPI' CHECK (payment_method IN ('UPI', 'CASH'));
ALTER TABLE requests ADD COLUMN IF NOT EXISTS payment_status TEXT DEFAULT 'PENDING' CHECK (payment_status IN ('PENDING', 'SUBMITTED', 'CONFIRMED'));
ALTER TABLE requests ADD COLUMN IF NOT EXISTS payment_ref TEXT;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS accepted_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS shopping_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS purchased_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS on_the_way_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS delivered_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP;
ALTER TABLE requests ADD COLUMN IF NOT EXISTS expires_at TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_requests_runner ON requests (runner_id);
CREATE INDEX IF NOT EXISTS idx_requests_status ON requests (status);

-- 5. Runner rejections (per-runner reject without cancelling for others)
CREATE TABLE IF NOT EXISTS request_rejections (
  request_id UUID NOT NULL REFERENCES requests(id) ON DELETE CASCADE,
  runner_id  UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  created_at TIMESTAMP DEFAULT now(),
  PRIMARY KEY (request_id, runner_id)
);

-- 6. Notification history
CREATE TABLE IF NOT EXISTS notifications (
  id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id      UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  title        TEXT NOT NULL,
  body         TEXT NOT NULL,
  type         TEXT NOT NULL,
  reference_id UUID,
  is_read      BOOLEAN DEFAULT false,
  created_at   TIMESTAMP DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user ON notifications (user_id, created_at DESC);
