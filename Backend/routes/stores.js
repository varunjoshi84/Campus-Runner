const router = require('express').Router();
const auth = require('../middleware/auth');
const { sequelize } = require('../models');

// GET /stores?lat=&lng=&search=&category=
router.get('/', auth, async (req, res) => {
  const lat = req.query.lat != null ? parseFloat(req.query.lat) : null;
  const lng = req.query.lng != null ? parseFloat(req.query.lng) : null;
  const search = (req.query.search || '').trim();
  const category = (req.query.category || '').trim();
  const hasCoords = lat != null && !isNaN(lat) && lng != null && !isNaN(lng);

  const conditions = [];
  const replacements = {};

  if (search) {
    conditions.push('(s.name ILIKE :search OR s.category ILIKE :search OR s.address ILIKE :search)');
    replacements.search = `%${search}%`;
  }
  if (category && category.toLowerCase() !== 'all') {
    conditions.push('s.category ILIKE :category');
    replacements.category = `%${category}%`;
  }
  if (hasCoords) {
    replacements.lat = lat;
    replacements.lng = lng;
  }

  const whereSql = conditions.length > 0 ? `WHERE ${conditions.join(' AND ')}` : '';
  const distanceSql = hasCoords
    ? `ROUND(
         ST_Distance(
           COALESCE(s.location, ST_SetSRID(ST_MakePoint(s.lng, s.lat), 4326)::geography),
           ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography
         )
       )::int`
    : 'NULL';

  const orderSql = hasCoords ? '"distanceMeters" ASC NULLS LAST, s.name ASC' : 's.name ASC';

  const [rows] = await sequelize.query(
    `SELECT
       s.id,
       s.name,
       s.category,
       s.lat,
       s.lng,
       s.place_id AS "placeId",
       s.address,
       ${distanceSql} AS "distanceMeters"
     FROM stores s
     ${whereSql}
     ORDER BY ${orderSql}`,
    { replacements }
  );

  res.json(rows);
});

module.exports = router;
