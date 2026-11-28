const router = require('express').Router();
const auth = require('../middleware/auth');
const { User } = require('../models');

// GET /users/me
router.get('/me', auth, async (req, res) => {
  const user = await User.findByPk(req.uid, {
    attributes: ['id', 'name', 'email', 'phone', 'avatarUrl'],
  });
  if (!user) return res.sendStatus(404);
  res.json(user);
});

// PATCH /users/me  { name?, phone?, avatarUrl? }
router.patch('/me', auth, async (req, res) => {
  const { phone, name, avatarUrl } = req.body;
  const updates = {};

  if (phone !== undefined) {
    if (phone !== null && phone !== '' && !/^\+?\d{10,13}$/.test(String(phone).trim())) {
      return res.status(400).json({ error: 'Invalid phone number' });
    }
    updates.phone = phone ? String(phone).trim() : null;
  }

  if (name !== undefined) {
    if (!String(name).trim()) {
      return res.status(400).json({ error: 'Name cannot be empty' });
    }
    updates.name = String(name).trim();
  }

  if (avatarUrl !== undefined) {
    updates.avatarUrl = avatarUrl ? String(avatarUrl).trim() : null;
  }

  if (Object.keys(updates).length === 0) {
    return res.status(400).json({ error: 'No fields to update' });
  }

  const [affected] = await User.update(updates, { where: { id: req.uid } });
  if (!affected) return res.sendStatus(404);

  const updated = await User.findByPk(req.uid, {
    attributes: ['id', 'name', 'email', 'phone', 'avatarUrl'],
  });
  res.status(200).json(updated);
});

module.exports = router;
