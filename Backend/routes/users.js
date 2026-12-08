const router = require('express').Router();
const auth = require('../middleware/auth');
const { sequelize, User, Run, Request, RequestRejection, Notification, Op } = require('../models');
const { emitToAll } = require('../realtime');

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

// DELETE /users/me -> Permanently delete authenticated user & associated data
router.delete('/me', auth, async (req, res) => {
  const uid = req.uid;

  try {
    const deleted = await sequelize.transaction(async (t) => {
      const user = await User.findByPk(uid, { transaction: t });
      if (!user) return false;

      const userRuns = await Run.findAll({
        where: { runnerId: uid },
        attributes: ['id'],
        transaction: t,
      });
      const runIds = userRuns.map((r) => r.id);

      const userRequests = await Request.findAll({
        where: { requesterId: uid },
        attributes: ['id'],
        transaction: t,
      });
      const userRequestIds = userRequests.map((r) => r.id);

      await Notification.destroy({ where: { userId: uid }, transaction: t });

      await RequestRejection.destroy({
        where: {
          [Op.or]: [
            { runnerId: uid },
            ...(userRequestIds.length > 0 ? [{ requestId: { [Op.in]: userRequestIds } }] : []),
          ],
        },
        transaction: t,
      });

      if (runIds.length > 0) {
        await Request.update(
          { runId: null },
          { where: { runId: { [Op.in]: runIds } }, transaction: t }
        );
      }

      await Request.update(
        { runnerId: null },
        { where: { runnerId: uid }, transaction: t }
      );

      await Request.destroy({ where: { requesterId: uid }, transaction: t });
      await Run.destroy({ where: { runnerId: uid }, transaction: t });
      await User.destroy({ where: { id: uid }, transaction: t });

      return true;
    });

    if (!deleted) return res.sendStatus(404);

    emitToAll('runner_availability', { runnerId: uid, available: false });
    res.json({ ok: true, message: 'Account and associated data permanently deleted.' });
  } catch (err) {
    console.error('Account deletion error:', err.message);
    res.status(500).json({ error: 'Failed to delete account' });
  }
});

module.exports = router;
