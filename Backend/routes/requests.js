const router = require('express').Router();
const auth = require('../middleware/auth');
const { sequelize, Request, Run, User, RequestRejection, Op } = require('../models');
const { emitToUser, emitToAvailableRunners, notifyUser } = require('../realtime');

const ALL_STATUSES = [
  'OPEN',
  'ACCEPTED',
  'SHOPPING',
  'PURCHASED',
  'BOUGHT',
  'ON_THE_WAY',
  'DELIVERED',
  'CANCELLED',
  'EXPIRED',
];

const ALLOWED_TRANSITIONS = {
  OPEN: ['ACCEPTED', 'CANCELLED', 'EXPIRED'],
  ACCEPTED: ['SHOPPING', 'PURCHASED', 'BOUGHT', 'ON_THE_WAY', 'DELIVERED', 'CANCELLED'],
  SHOPPING: ['PURCHASED', 'BOUGHT', 'ON_THE_WAY', 'DELIVERED', 'CANCELLED'],
  PURCHASED: ['ON_THE_WAY', 'DELIVERED'],
  BOUGHT: ['ON_THE_WAY', 'DELIVERED'],
  ON_THE_WAY: ['DELIVERED'],
  DELIVERED: [],
  CANCELLED: [],
  EXPIRED: [],
};

const STALE_LOCATION_MS = 15 * 60 * 1000;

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

function serializeRequest(q, { isRunnerView = false, runnerLat = null, runnerLng = null } = {}) {
  const runnerUser = q.assignedRunner || (q.run && q.run.runner) || null;
  const isUnlocked = !['OPEN', 'CANCELLED', 'EXPIRED'].includes(q.status);
  const resolvedShopName = q.shopName || (q.run ? q.run.storeName : null);
  const resolvedShopLat = q.shopLat ?? (q.run ? q.run.lat : null);
  const resolvedShopLng = q.shopLng ?? (q.run ? q.run.lng : null);

  return {
    id: q.id,
    runId: q.runId || '',
    requesterId: q.requesterId,
    runnerId: q.runnerId || (q.run ? q.run.runnerId : null),
    item: q.item,
    items: Array.isArray(q.items) ? q.items : [],
    tip: q.tip,
    estimatedCost: q.estimatedCost ?? 0,
    actualCost: q.actualCost ?? null,
    status: q.status,
    createdAt: q.createdAt,
    storeName: resolvedShopName,
    shopLat: resolvedShopLat,
    shopLng: resolvedShopLng,
    deliveryLocation: q.deliveryLocation || null,
    deliveryInstructions: q.deliveryInstructions || null,
    paymentMethod: q.paymentMethod || 'UPI',
    paymentStatus: q.paymentStatus || 'PENDING',
    paymentRef: q.paymentRef || null,
    acceptedAt: q.acceptedAt || null,
    shoppingAt: q.shoppingAt || null,
    purchasedAt: q.purchasedAt || null,
    onTheWayAt: q.onTheWayAt || null,
    deliveredAt: q.deliveredAt || null,
    cancelledAt: q.cancelledAt || null,
    expiresAt: q.expiresAt || null,
    requesterName: q.requester ? q.requester.name : null,
    requesterPhone: isRunnerView && isUnlocked && q.requester ? q.requester.phone : null,
    runnerName: runnerUser ? runnerUser.name : null,
    runnerPhone: !isRunnerView && isUnlocked && runnerUser ? runnerUser.phone : null,
    distanceMeters:
      runnerLat != null && runnerLng != null
        ? haversineMeters(runnerLat, runnerLng, resolvedShopLat, resolvedShopLng)
        : null,
  };
}

// POST /requests  (Supports both legacy { runId, item, tip } and full Buy For Me payload)
router.post('/', auth, async (req, res) => {
  const {
    runId,
    shopName,
    shopLat,
    shopLng,
    items,
    item,
    tip,
    estimatedCost,
    deliveryLocation,
    deliveryInstructions,
    paymentMethod,
  } = req.body;

  if (!Number.isInteger(tip) || tip < 0) {
    return res.status(400).json({ error: 'Valid non-negative integer tip is required' });
  }

  const normalizedItems = Array.isArray(items)
    ? items
        .filter((i) => i && String(i.name || '').trim())
        .map((i) => ({
          name: String(i.name).trim(),
          quantity: Math.max(1, parseInt(i.quantity, 10) || 1),
          estimatedPrice: Math.max(0, parseInt(i.estimatedPrice, 10) || 0),
        }))
    : [];

  const summaryItem =
    (item && String(item).trim()) ||
    normalizedItems.map((i) => `${i.quantity}x ${i.name}`).join(', ');

  if (!summaryItem) {
    return res.status(400).json({ error: 'At least one item is required' });
  }

  const computedEstimatedCost =
    Number.isInteger(estimatedCost) && estimatedCost >= 0
      ? estimatedCost
      : normalizedItems.reduce((sum, i) => sum + i.quantity * i.estimatedPrice, 0);

  let targetRun = null;
  if (runId) {
    targetRun = await Run.findOne({
      where: {
        id: runId,
        active: true,
        expiresAt: { [Op.gt]: new Date() },
        runnerId: { [Op.ne]: req.uid },
      },
    });
    if (!targetRun) {
      return res.status(400).json({ error: 'Run not available' });
    }
  } else if (!shopName || !String(shopName).trim()) {
    return res.status(400).json({ error: 'Either runId or shopName is required' });
  }

  const resolvedMethod = paymentMethod === 'CASH' ? 'CASH' : 'UPI';
  const expiresAt = new Date(Date.now() + 45 * 60 * 1000);

  const created = await Request.create({
    runId: targetRun ? targetRun.id : null,
    requesterId: req.uid,
    runnerId: null,
    item: summaryItem,
    items: normalizedItems,
    tip,
    estimatedCost: computedEstimatedCost,
    shopName: (shopName && String(shopName).trim()) || (targetRun ? targetRun.storeName : null),
    shopLat: typeof shopLat === 'number' ? shopLat : targetRun ? targetRun.lat : null,
    shopLng: typeof shopLng === 'number' ? shopLng : targetRun ? targetRun.lng : null,
    deliveryLocation: deliveryLocation ? String(deliveryLocation).trim() : null,
    deliveryInstructions: deliveryInstructions ? String(deliveryInstructions).trim() : null,
    paymentMethod: resolvedMethod,
    paymentStatus: 'PENDING',
    status: 'OPEN',
    expiresAt,
  });

  const payload = serializeRequest(created);

  // Notify eligible nearby runners
  if (targetRun) {
    await notifyUser(targetRun.runnerId, {
      title: 'New Campus Runner Request',
      body: `${summaryItem} from ${payload.storeName} (+₹${tip} reward)`,
      type: 'NEW_REQUEST',
      referenceId: created.id,
      event: 'new_request',
      payload,
    });
  } else {
    const staleCutoff = new Date(Date.now() - STALE_LOCATION_MS);
    const activeRuns = await Run.findAll({
      where: {
        active: true,
        isAvailable: true,
        expiresAt: { [Op.gt]: new Date() },
        lastSeenAt: { [Op.gte]: staleCutoff },
        runnerId: { [Op.ne]: req.uid },
      },
    });

    for (const r of activeRuns) {
      const dist =
        payload.shopLat != null && payload.shopLng != null
          ? haversineMeters(r.lat, r.lng, payload.shopLat, payload.shopLng)
          : 0;
      if (dist == null || dist <= 3000) {
        await notifyUser(r.runnerId, {
          title: 'New Buy-For-Me Request Nearby',
          body: `${summaryItem} at ${payload.storeName} (+₹${tip} reward)`,
          type: 'NEW_REQUEST',
          referenceId: created.id,
          event: 'new_request',
          payload: { ...payload, distanceMeters: dist },
        });
      }
    }
  }

  res.status(201).json(payload);
});

// GET /requests/incoming -> Runner's assigned requests + eligible open nearby requests
router.get('/incoming', auth, async (req, res) => {
  const myActiveRun = await Run.findOne({
    where: {
      runnerId: req.uid,
      active: true,
      isAvailable: true,
      expiresAt: { [Op.gt]: new Date() },
    },
  });

  // 1. Requests explicitly assigned to this runner or tied to their runs
  const assignedOrRunRequests = await Request.findAll({
    where: {
      [Op.or]: [{ runnerId: req.uid }],
    },
    include: [
      { model: Run, as: 'run', attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'] },
      { model: User, as: 'requester', attributes: ['name', 'phone'] },
      { model: User, as: 'assignedRunner', attributes: ['name', 'phone'] },
    ],
    order: [['createdAt', 'DESC']],
  });

  // Also include legacy run-tied requests where runner_id wasn't populated yet
  const runTiedRequests = await Request.findAll({
    where: { runnerId: null },
    include: [
      {
        model: Run,
        as: 'run',
        where: { runnerId: req.uid },
        attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'],
      },
      { model: User, as: 'requester', attributes: ['name', 'phone'] },
    ],
    order: [['createdAt', 'DESC']],
  });

  const rejections = await RequestRejection.findAll({
    where: { runnerId: req.uid },
    attributes: ['requestId'],
  });
  const rejectedIds = new Set(rejections.map((r) => r.requestId));

  // 2. Open unassigned broadcast requests (only if runner is currently available)
  let openNearbyRequests = [];
  if (myActiveRun) {

    const openWhere = {
      status: 'OPEN',
      runId: null,
      runnerId: null,
      requesterId: { [Op.ne]: req.uid },
    };
    if (rejectedIds.size > 0) {
      openWhere.id = { [Op.notIn]: [...rejectedIds] };
    }

    const candidates = await Request.findAll({
      where: openWhere,
      include: [{ model: User, as: 'requester', attributes: ['name', 'phone'] }],
      order: [['createdAt', 'DESC']],
    });

    openNearbyRequests = candidates.filter((q) => {
      if (q.expiresAt && new Date(q.expiresAt) < new Date()) return false;
      if (q.shopLat == null || q.shopLng == null) return true;
      const dist = haversineMeters(myActiveRun.lat, myActiveRun.lng, q.shopLat, q.shopLng);
      return dist == null || dist <= 3000;
    });
  }

  const seen = new Set();
  const combined = [];
  for (const q of [...assignedOrRunRequests, ...runTiedRequests, ...openNearbyRequests]) {
    if (q.status === 'OPEN' && rejectedIds.has(q.id)) continue;
    if (!seen.has(q.id)) {
      seen.add(q.id);
      combined.push(
        serializeRequest(q, {
          isRunnerView: true,
          runnerLat: myActiveRun ? myActiveRun.lat : null,
          runnerLng: myActiveRun ? myActiveRun.lng : null,
        })
      );
    }
  }

  combined.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  res.json(combined);
});

// GET /requests/mine -> Customer's own orders
router.get('/mine', auth, async (req, res) => {
  const requests = await Request.findAll({
    where: { requesterId: req.uid },
    include: [
      {
        model: Run,
        as: 'run',
        attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'],
        include: [{ model: User, as: 'runner', attributes: ['name', 'phone'] }],
      },
      { model: User, as: 'assignedRunner', attributes: ['name', 'phone'] },
    ],
    order: [['createdAt', 'DESC']],
  });

  res.json(requests.map((q) => serializeRequest(q, { isRunnerView: false })));
});

// GET /requests/:id -> Single order detail
router.get('/:id', auth, async (req, res) => {
  const q = await Request.findByPk(req.params.id, {
    include: [
      {
        model: Run,
        as: 'run',
        attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'],
        include: [{ model: User, as: 'runner', attributes: ['name', 'phone'] }],
      },
      { model: User, as: 'requester', attributes: ['name', 'phone'] },
      { model: User, as: 'assignedRunner', attributes: ['name', 'phone'] },
    ],
  });

  if (!q) return res.status(404).json({ error: 'Request not found' });

  const isRequester = q.requesterId === req.uid;
  const isAssignedRunner = q.runnerId === req.uid || (q.run && q.run.runnerId === req.uid);
  if (!isRequester && !isAssignedRunner && q.status !== 'OPEN') {
    return res.status(403).json({ error: 'Not allowed' });
  }

  res.json(serializeRequest(q, { isRunnerView: !isRequester }));
});

// POST /requests/:id/reject -> Runner declines an open broadcast request
router.post('/:id/reject', auth, async (req, res) => {
  const q = await Request.findByPk(req.params.id);
  if (!q) return res.status(404).json({ error: 'Request not found' });

  await RequestRejection.findOrCreate({
    where: { requestId: q.id, runnerId: req.uid },
  });

  emitToUser(req.uid, 'request_rejected', { requestId: q.id });
  res.json({ ok: true });
});

// POST /requests/:id/payment -> Customer submits UPI/Cash payment or Runner confirms receipt
router.post('/:id/payment', auth, async (req, res) => {
  const { paymentMethod, paymentRef, confirmPayment } = req.body;
  const q = await Request.findByPk(req.params.id, {
    include: [{ model: Run, as: 'run', attributes: ['runnerId'] }],
  });
  if (!q) return res.status(404).json({ error: 'Request not found' });

  const isRequester = q.requesterId === req.uid;
  const isRunner = q.runnerId === req.uid || (q.run && q.run.runnerId === req.uid);

  if (!isRequester && !isRunner) {
    return res.status(403).json({ error: 'Not allowed' });
  }

  if (confirmPayment) {
    if (!isRunner) {
      return res.status(403).json({ error: 'Only the assigned runner can confirm payment receipt' });
    }
    if (q.paymentStatus !== 'SUBMITTED') {
      return res.status(400).json({ error: 'No payment has been submitted yet' });
    }
    q.paymentStatus = 'CONFIRMED';
    await q.save();
    await notifyUser(q.requesterId, {
      title: 'Payment Confirmed',
      body: `Runner confirmed ₹${(q.actualCost ?? q.estimatedCost ?? 0) + q.tip} payment for ${q.item}`,
      type: 'PAYMENT_CONFIRMED',
      referenceId: q.id,
      event: 'order_status_updated',
      payload: serializeRequest(q),
    });
  } else {
    if (!isRequester) {
      return res.status(403).json({ error: 'Only customer can submit payment' });
    }
    if (paymentMethod && !['UPI', 'CASH'].includes(paymentMethod)) {
      return res.status(400).json({ error: 'Invalid payment method' });
    }
    if (paymentMethod) q.paymentMethod = paymentMethod;
    if (paymentRef) q.paymentRef = String(paymentRef).trim();
    q.paymentStatus = 'SUBMITTED';
    await q.save();

    const runnerTarget = q.runnerId || (q.run ? q.run.runnerId : null);
    if (runnerTarget) {
      await notifyUser(runnerTarget, {
        title: 'Payment Submitted',
        body: `Customer submitted ${q.paymentMethod} payment for ${q.item}`,
        type: 'PAYMENT_SUBMITTED',
        referenceId: q.id,
        event: 'order_status_updated',
        payload: serializeRequest(q, { isRunnerView: true }),
      });
    }
  }

  res.json(serializeRequest(q, { isRunnerView: isRunner }));
});

// Shared atomic accept helper
async function atomicAcceptRequest(requestId, runnerUid) {
  return sequelize.transaction(async (t) => {
    const existing = await Request.findByPk(requestId, {
      transaction: t,
      lock: t.LOCK.UPDATE,
    });

    if (!existing) {
      return { errorStatus: 404, error: 'Request not found' };
    }
    if (existing.requesterId === runnerUid) {
      return { errorStatus: 403, error: 'Not allowed' };
    }
    if (existing.runId) {
      const run = await Run.findByPk(existing.runId, { attributes: ['runnerId'], transaction: t });
      if (run && run.runnerId !== runnerUid) {
        return { errorStatus: 403, error: 'Not allowed' };
      }
    }
    if (existing.status !== 'OPEN' || (existing.runnerId && existing.runnerId !== runnerUid)) {
      return { errorStatus: 409, error: 'Request already accepted by another runner' };
    }

    const now = new Date();
    const [affected] = await Request.update(
      { status: 'ACCEPTED', runnerId: runnerUid, acceptedAt: now },
      {
        where: {
          id: requestId,
          status: 'OPEN',
          requesterId: { [Op.ne]: runnerUid },
        },
        transaction: t,
      }
    );

    if (!affected) {
      return { errorStatus: 409, error: 'Request already accepted by another runner' };
    }

    const updated = await Request.findByPk(requestId, {
      include: [
        { model: Run, as: 'run', attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'] },
        { model: User, as: 'requester', attributes: ['name', 'phone'] },
        { model: User, as: 'assignedRunner', attributes: ['name', 'phone'] },
      ],
      transaction: t,
    });

    return { updated };
  });
}

// POST /requests/:id/accept
router.post('/:id/accept', auth, async (req, res) => {
  const result = await atomicAcceptRequest(req.params.id, req.uid);
  if (result.errorStatus) {
    return res.status(result.errorStatus).json({ error: result.error });
  }

  const customerPayload = serializeRequest(result.updated, { isRunnerView: false });
  const runnerPayload = serializeRequest(result.updated, { isRunnerView: true });

  await notifyUser(result.updated.requesterId, {
    title: 'Request Accepted!',
    body: `${customerPayload.runnerName || 'A runner'} accepted your request for ${result.updated.item}`,
    type: 'REQUEST_ACCEPTED',
    referenceId: result.updated.id,
    event: 'request_accepted',
    payload: customerPayload,
  });

  emitToAvailableRunners('request_taken', { requestId: result.updated.id });
  emitToAll('order_status_updated', { requestId: result.updated.id, status: 'ACCEPTED' });
  res.json(runnerPayload);
});

// PATCH /requests/:id  { status, actualCost? }
router.patch('/:id', auth, async (req, res) => {
  const { status, actualCost } = req.body;
  if (!ALL_STATUSES.includes(status)) {
    return res.status(400).json({ error: 'Invalid status' });
  }

  if (status === 'ACCEPTED') {
    const result = await atomicAcceptRequest(req.params.id, req.uid);
    if (result.errorStatus) {
      return res.status(result.errorStatus).json({ error: result.error });
    }
    const customerPayload = serializeRequest(result.updated, { isRunnerView: false });
    const runnerPayload = serializeRequest(result.updated, { isRunnerView: true });

    await notifyUser(result.updated.requesterId, {
      title: 'Request Accepted!',
      body: `${customerPayload.runnerName || 'A runner'} accepted your request for ${result.updated.item}`,
      type: 'REQUEST_ACCEPTED',
      referenceId: result.updated.id,
      event: 'request_accepted',
      payload: customerPayload,
    });
    emitToAvailableRunners('request_taken', { requestId: result.updated.id });
    emitToAll('order_status_updated', { requestId: result.updated.id, status: 'ACCEPTED' });
    return res.json(runnerPayload);
  }

  const request = await Request.findByPk(req.params.id, {
    include: [
      { model: Run, as: 'run', attributes: ['id', 'runnerId', 'storeName', 'lat', 'lng'] },
      { model: User, as: 'requester', attributes: ['name', 'phone'] },
      { model: User, as: 'assignedRunner', attributes: ['name', 'phone'] },
    ],
  });

  if (!request) {
    return res.status(404).json({ error: 'Request not found' });
  }

  const isRunner =
    request.runnerId === req.uid || (request.run && request.run.runnerId === req.uid);
  const isRequester = request.requesterId === req.uid;

  const canUpdate = status === 'CANCELLED' ? isRequester || isRunner : isRunner;
  if (!canUpdate) {
    return res.status(403).json({ error: 'Not allowed' });
  }

  const allowedNext = ALLOWED_TRANSITIONS[request.status] || [];
  if (!allowedNext.includes(status)) {
    return res.status(400).json({ error: `Invalid transition from ${request.status} to ${status}` });
  }

  const now = new Date();
  request.status = status;
  if (status === 'SHOPPING') request.shoppingAt = now;
  if (status === 'PURCHASED' || status === 'BOUGHT') request.purchasedAt = now;
  if (status === 'ON_THE_WAY') request.onTheWayAt = now;
  if (status === 'DELIVERED') request.deliveredAt = now;
  if (status === 'CANCELLED') request.cancelledAt = now;

  if (Number.isInteger(actualCost) && actualCost >= 0) {
    request.actualCost = actualCost;
  }

  await request.save();

  const customerPayload = serializeRequest(request, { isRunnerView: false });
  const runnerPayload = serializeRequest(request, { isRunnerView: true });

  const statusLabels = {
    SHOPPING: 'Runner is shopping for your items',
    PURCHASED: 'Items purchased!',
    BOUGHT: 'Items bought!',
    ON_THE_WAY: 'Runner is on the way to you',
    DELIVERED: 'Order delivered!',
    CANCELLED: 'Request was cancelled',
  };

  if (isRunner) {
    await notifyUser(request.requesterId, {
      title: `Order ${status.replace('_', ' ')}`,
      body: `${statusLabels[status] || status} (${request.item})`,
      type: `ORDER_${status}`,
      referenceId: request.id,
      event: 'order_status_updated',
      payload: customerPayload,
    });
  } else if (isRequester && status === 'CANCELLED') {
    const runnerTarget = request.runnerId || (request.run ? request.run.runnerId : null);
    if (runnerTarget) {
      await notifyUser(runnerTarget, {
        title: 'Request Cancelled',
        body: `Customer cancelled request for ${request.item}`,
        type: 'ORDER_CANCELLED',
        referenceId: request.id,
        event: 'request_cancelled',
        payload: runnerPayload,
      });
    }
    emitToAvailableRunners('request_cancelled', { requestId: request.id });
  }

  res.json(isRunner ? runnerPayload : customerPayload);
});

module.exports = router;
