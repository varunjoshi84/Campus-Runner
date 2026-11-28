const router = require('express').Router();
const auth = require('../middleware/auth');
const { Notification } = require('../models');

// GET /notifications
router.get('/', auth, async (req, res) => {
  const items = await Notification.findAll({
    where: { userId: req.uid },
    order: [['createdAt', 'DESC']],
    limit: 50,
  });
  const unreadCount = items.filter((n) => !n.isRead).length;
  res.json({ unreadCount, notifications: items });
});

// PATCH /notifications/:id/read
router.patch('/:id/read', auth, async (req, res) => {
  const [affected] = await Notification.update(
    { isRead: true },
    { where: { id: req.params.id, userId: req.uid } }
  );
  res.sendStatus(affected ? 200 : 404);
});

// POST /notifications/read-all
router.post('/read-all', auth, async (req, res) => {
  await Notification.update(
    { isRead: true },
    { where: { userId: req.uid, isRead: false } }
  );
  res.sendStatus(200);
});

module.exports = router;
