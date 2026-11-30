const { Server } = require('socket.io');
const jwt = require('jsonwebtoken');
const { Notification } = require('./models');

let io = null;

function initSocket(httpServer) {
  io = new Server(httpServer, {
    cors: { origin: '*' },
    transports: ['websocket', 'polling'],
  });

  io.use((socket, next) => {
    try {
      const raw =
        socket.handshake.auth?.token ||
        socket.handshake.headers?.authorization ||
        socket.handshake.query?.token ||
        '';
      const token = String(raw).replace(/^Bearer\s+/i, '').trim();
      if (!token) return next(new Error('Unauthorized'));
      const payload = jwt.verify(token, process.env.JWT_SECRET);
      socket.uid = payload.uid;
      next();
    } catch {
      next(new Error('Unauthorized'));
    }
  });

  io.on('connection', (socket) => {
    socket.join(`user:${socket.uid}`);

    socket.on('runner:subscribe', (available) => {
      if (available) {
        socket.join('runners:available');
      } else {
        socket.leave('runners:available');
      }
    });

    // Real-time Chat event handling
    socket.on('chat:join', (requestId) => {
      if (requestId) {
        socket.join(`request:${requestId}`);
      }
    });

    socket.on('chat:send', (data) => {
      const { requestId, recipientId, text, senderName } = data || {};
      if (!text) return;
      const msg = {
        id: 'msg_' + Date.now() + '_' + Math.random().toString(36).substring(2, 7),
        requestId: String(requestId || ''),
        senderId: socket.uid,
        senderName: senderName || 'Campus Runner User',
        text: String(text).trim(),
        timestamp: Date.now()
      };
      if (recipientId) {
        io.to(`user:${recipientId}`).emit('chat:message', msg);
      }
      if (requestId) {
        io.to(`request:${requestId}`).emit('chat:message', msg);
      }
      io.to(`user:${socket.uid}`).emit('chat:message', msg);
    });
  });

  return io;
}

function emitToUser(userId, event, payload) {
  if (!io || !userId) return;
  io.to(`user:${userId}`).emit(event, payload);
}

function emitToAvailableRunners(event, payload) {
  if (!io) return;
  io.to('runners:available').emit(event, payload);
}

function emitToAll(event, payload) {
  if (!io) return;
  io.emit(event, payload);
}

async function notifyUser(userId, { title, body, type, referenceId = null, event = null, payload = null }) {
  if (!userId) return null;
  try {
    const notification = await Notification.create({
      userId,
      title,
      body,
      type,
      referenceId,
    });
    if (io) {
      io.to(`user:${userId}`).emit('notification', {
        id: notification.id,
        title: notification.title,
        body: notification.body,
        type: notification.type,
        referenceId: notification.referenceId,
        isRead: notification.isRead,
        createdAt: notification.createdAt,
      });
      if (event && payload) {
        io.to(`user:${userId}`).emit(event, payload);
      }
    }
    return notification;
  } catch (err) {
    console.error('Notification error:', err.message);
    return null;
  }
}

module.exports = {
  initSocket,
  emitToUser,
  emitToAvailableRunners,
  emitToAll,
  notifyUser,
};
