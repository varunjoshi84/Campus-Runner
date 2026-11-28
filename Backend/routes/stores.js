const router = require('express').Router();
const auth = require('../middleware/auth');
const { Store, Op } = require('../models');

function haversineMeters(lat1, lng1, lat2, lng2) {
  if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) return null;
  const R = 6371000;
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}

// GET /stores?lat=&lng=&search=&category=
router.get('/', auth, async (req, res) => {
  const lat = req.query.lat != null ? parseFloat(req.query.lat) : null;
  const lng = req.query.lng != null ? parseFloat(req.query.lng) : null;
  const search = (req.query.search || '').trim();
  const category = (req.query.category || '').trim();

  const where = {};
  if (search) {
    where[Op.or] = [
      { name: { [Op.iLike]: `%${search}%` } },
      { category: { [Op.iLike]: `%${search}%` } },
      { address: { [Op.iLike]: `%${search}%` } },
    ];
  }
  if (category && category.toLowerCase() !== 'all') {
    where.category = { [Op.iLike]: `%${category}%` };
  }

  const stores = await Store.findAll({ where, order: [['name', 'ASC']] });
  const result = stores.map((s) => ({
    id: s.id,
    name: s.name,
    category: s.category,
    lat: s.lat,
    lng: s.lng,
    placeId: s.placeId,
    address: s.address,
    distanceMeters:
      lat != null && !isNaN(lat) && lng != null && !isNaN(lng)
        ? haversineMeters(lat, lng, s.lat, s.lng)
        : null,
  }));

  if (lat != null && !isNaN(lat) && lng != null && !isNaN(lng)) {
    result.sort((a, b) => (a.distanceMeters ?? 999999) - (b.distanceMeters ?? 999999));
  }

  res.json(result);
});

module.exports = router;
