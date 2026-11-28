const router = require('express').Router();
const auth = require('../middleware/auth');
const { sequelize, Run, Request, User, Op } = require('../models');
const { emitToAvailableRunners } = require('../realtime');

const STALE_LOCATION_MS = 15 * 60 * 1000; // 15 minutes

// GET /runs?lat=..&lng=..&search=..&radiusKm=..
router.get('/', auth, async (req, res) => {
  const lat = parseFloat(req.query.lat);
  const lng = parseFloat(req.query.lng);
  const search = (req.query.search || '').trim();
  const radiusKm = Math.min(Math.max(parseFloat(req.query.radiusKm) || 2.0, 0.2), 10.0);

  if (isNaN(lat) || isNaN(lng)) {
    return res.status(400).json({ error: 'lat/lng required' });
  }

  const radiusMeters = radiusKm * 1000;
  const now = new Date();
  const staleCutoff = new Date(now.getTime() - STALE_LOCATION_MS);

  const [rows] = await sequelize.query(
    `SELECT
       r.id,
       r.runner_id AS "runnerId",
       r.store_name AS "storeName",
       r.lat,
       r.lng,
       r.is_available AS "isAvailable",
       r.last_seen_at AS "lastSeenAt",
       r.expires_at AS "expiresAt",
       u.name AS "runnerName",
       ROUND(
         ST_Distance(
           COALESCE(r.location, ST_SetSRID(ST_MakePoint(r.lng, r.lat), 4326)::geography),
           ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography
         )
       )::int AS "distanceMeters"
     FROM runs r
     LEFT JOIN users u ON u.id = r.runner_id
     WHERE r.active = true
       AND r.is_available = true
       AND r.expires_at > (:now::timestamptz AT TIME ZONE 'UTC')
       AND r.last_seen_at >= (:staleCutoff::timestamptz AT TIME ZONE 'UTC')
       AND ST_DWithin(
         COALESCE(r.location, ST_SetSRID(ST_MakePoint(r.lng, r.lat), 4326)::geography),
         ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
         :radiusMeters
       )
       ${search ? 'AND r.store_name ILIKE :search' : ''}
     ORDER BY "distanceMeters" ASC, r.last_seen_at DESC`,
    {
      replacements: {
        lat,
        lng,
        radiusMeters,
        now: now.toISOString(),
        staleCutoff: staleCutoff.toISOString(),
        search: `%${search}%`,
      },
    }
  );

  res.json(rows);
});

// GET /runs/mine -> active run of current user (or null)
router.get('/mine', auth, async (req, res) => {
  const run = await Run.findOne({
    where: {
      runnerId: req.uid,
      active: true,
      expiresAt: { [Op.gt]: new Date() },
    },
    attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng', 'isAvailable', 'lastSeenAt', 'expiresAt'],
  });
  res.json(run || null);
});

// GET /runs/history -> runner dashboard stats & past runs
router.get('/history', auth, async (req, res) => {
  const pastRuns = await Run.findAll({
    where: { runnerId: req.uid },
    order: [['createdAt', 'DESC']],
    limit: 30,
  });

  const deliveredRequests = await Request.findAll({
    where: {
      status: 'DELIVERED',
      [Op.or]: [{ runnerId: req.uid }],
    },
    order: [['deliveredAt', 'DESC']],
  });

  // Also include legacy delivered requests linked via run.runnerId where runnerId column wasn't set
  const legacyDelivered = await Request.findAll({
    where: {
      status: 'DELIVERED',
      runnerId: null,
    },
    include: [
      {
        model: Run,
        as: 'run',
        where: { runnerId: req.uid },
        attributes: ['id'],
      },
    ],
  });

  const allDelivered = [...deliveredRequests, ...legacyDelivered];
  const totalEarnings = allDelivered.reduce((sum, r) => sum + (r.tip || 0), 0);

  res.json({
    completedDeliveries: allDelivered.length,
    totalEarnings,
    runs: pastRuns,
  });
});

// POST /runs  { storeName?, lat, lng } -> Enable Runner Mode / "I'm at the store"
router.post('/', auth, async (req, res) => {
  const { storeName, lat, lng } = req.body;
  if (typeof lat !== 'number' || typeof lng !== 'number') {
    return res.status(400).json({ error: 'lat, lng required' });
  }

  const resolvedStore = (storeName && String(storeName).trim()) || 'Campus Runner';

  await Run.update(
    { active: false, isAvailable: false },
    { where: { runnerId: req.uid, active: true } }
  );

  const now = new Date();
  const expiresAt = new Date(now.getTime() + 60 * 60 * 1000); // 60 min active window, refreshed by heartbeat
  const run = await Run.create({
    runnerId: req.uid,
    storeName: resolvedStore,
    lat,
    lng,
    active: true,
    isAvailable: true,
    lastSeenAt: now,
    expiresAt,
  });

  emitToAvailableRunners('runner_availability', {
    runnerId: req.uid,
    runId: run.id,
    available: true,
    lat: run.lat,
    lng: run.lng,
    storeName: run.storeName,
  });

  res.status(201).json({
    id: run.id,
    runnerId: run.runnerId,
    storeName: run.storeName,
    lat: run.lat,
    lng: run.lng,
    isAvailable: run.isAvailable,
    lastSeenAt: run.lastSeenAt,
    expiresAt: run.expiresAt,
  });
});

// PATCH /runs/:id/location { lat, lng, storeName? } -> Heartbeat & live coordinate update
router.patch('/:id/location', auth, async (req, res) => {
  const { lat, lng, storeName } = req.body;
  if (typeof lat !== 'number' || typeof lng !== 'number') {
    return res.status(400).json({ error: 'lat, lng required' });
  }

  const now = new Date();
  const expiresAt = new Date(now.getTime() + 60 * 60 * 1000);
  const updates = { lat, lng, lastSeenAt: now, expiresAt, isAvailable: true };
  if (storeName && String(storeName).trim()) {
    updates.storeName = String(storeName).trim();
  }

  const [affected] = await Run.update(updates, {
    where: { id: req.params.id, runnerId: req.uid, active: true },
  });

  if (!affected) return res.sendStatus(404);
  res.json({ ok: true, lastSeenAt: now, expiresAt });
});

// POST /runs/:id/end -> Disable Runner Mode / "I'm leaving the store"
router.post('/:id/end', auth, async (req, res) => {
  const [affected] = await Run.update(
    { active: false, isAvailable: false },
    { where: { id: req.params.id, runnerId: req.uid } }
  );

  if (affected) {
    emitToAvailableRunners('runner_availability', {
      runnerId: req.uid,
      runId: req.params.id,
      available: false,
    });
  }

  res.sendStatus(affected ? 200 : 404);
});

// POST /runs/offline -> Turn off any active run for current user
router.post('/offline', auth, async (req, res) => {
  await Run.update(
    { active: false, isAvailable: false },
    { where: { runnerId: req.uid, active: true } }
  );
  emitToAvailableRunners('runner_availability', {
    runnerId: req.uid,
    available: false,
  });
  res.json({ ok: true });
});

module.exports = router;
