const { Sequelize, DataTypes, Op } = require('sequelize');

const databaseUrl = process.env.DATABASE_URL;
if (!databaseUrl) {
  console.warn('DATABASE_URL is not defined in environment variables.');
}

const isSupabase = databaseUrl && databaseUrl.includes('supabase.com');

const sequelize = new Sequelize(databaseUrl, {
  dialect: 'postgres',
  dialectOptions: isSupabase
    ? {
        ssl: {
          require: true,
          rejectUnauthorized: false,
        },
      }
    : {},
  logging: process.env.NODE_ENV === 'development' ? console.log : false,
  define: {
    timestamps: false,
    underscored: true,
    freezeTableName: true,
  },
});

const User = sequelize.define('users', {
  id: {
    type: DataTypes.UUID,
    defaultValue: DataTypes.UUIDV4,
    primaryKey: true,
  },
  googleId: {
    type: DataTypes.TEXT,
    field: 'google_id',
    unique: true,
    allowNull: true,
  },
  passwordHash: {
    type: DataTypes.TEXT,
    field: 'password_hash',
    allowNull: true,
  },
  name: {
    type: DataTypes.TEXT,
  },
  email: {
    type: DataTypes.TEXT,
  },
  phone: {
    type: DataTypes.TEXT,
  },
  avatarUrl: {
    type: DataTypes.TEXT,
    field: 'avatar_url',
    allowNull: true,
  },
  createdAt: {
    type: DataTypes.DATE,
    field: 'created_at',
    defaultValue: DataTypes.NOW,
  },
});

const Run = sequelize.define('runs', {
  id: {
    type: DataTypes.UUID,
    defaultValue: DataTypes.UUIDV4,
    primaryKey: true,
  },
  runnerId: {
    type: DataTypes.UUID,
    field: 'runner_id',
    allowNull: false,
    references: {
      model: 'users',
      key: 'id',
    },
  },
  storeName: {
    type: DataTypes.TEXT,
    field: 'store_name',
    allowNull: false,
  },
  lat: {
    type: DataTypes.DOUBLE,
    allowNull: false,
  },
  lng: {
    type: DataTypes.DOUBLE,
    allowNull: false,
  },
  active: {
    type: DataTypes.BOOLEAN,
    defaultValue: true,
  },
  isAvailable: {
    type: DataTypes.BOOLEAN,
    field: 'is_available',
    defaultValue: true,
  },
  lastSeenAt: {
    type: DataTypes.DATE,
    field: 'last_seen_at',
    defaultValue: DataTypes.NOW,
  },
  expiresAt: {
    type: DataTypes.DATE,
    field: 'expires_at',
    allowNull: false,
  },
  createdAt: {
    type: DataTypes.DATE,
    field: 'created_at',
    defaultValue: DataTypes.NOW,
  },
});

const Request = sequelize.define('requests', {
  id: {
    type: DataTypes.UUID,
    defaultValue: DataTypes.UUIDV4,
    primaryKey: true,
  },
  runId: {
    type: DataTypes.UUID,
    field: 'run_id',
    allowNull: true,
    references: {
      model: 'runs',
      key: 'id',
    },
  },
  requesterId: {
    type: DataTypes.UUID,
    field: 'requester_id',
    allowNull: false,
    references: {
      model: 'users',
      key: 'id',
    },
  },
  runnerId: {
    type: DataTypes.UUID,
    field: 'runner_id',
    allowNull: true,
    references: {
      model: 'users',
      key: 'id',
    },
  },
  item: {
    type: DataTypes.TEXT,
    allowNull: false,
  },
  tip: {
    type: DataTypes.INTEGER,
    allowNull: false,
    validate: {
      min: 0,
    },
  },
  status: {
    type: DataTypes.STRING,
    defaultValue: 'OPEN',
    allowNull: false,
  },
  shopName: {
    type: DataTypes.TEXT,
    field: 'shop_name',
    allowNull: true,
  },
  shopLat: {
    type: DataTypes.DOUBLE,
    field: 'shop_lat',
    allowNull: true,
  },
  shopLng: {
    type: DataTypes.DOUBLE,
    field: 'shop_lng',
    allowNull: true,
  },
  items: {
    type: DataTypes.JSONB,
    defaultValue: [],
  },
  estimatedCost: {
    type: DataTypes.INTEGER,
    field: 'estimated_cost',
    defaultValue: 0,
  },
  actualCost: {
    type: DataTypes.INTEGER,
    field: 'actual_cost',
    allowNull: true,
  },
  deliveryLocation: {
    type: DataTypes.TEXT,
    field: 'delivery_location',
    allowNull: true,
  },
  deliveryInstructions: {
    type: DataTypes.TEXT,
    field: 'delivery_instructions',
    allowNull: true,
  },
  paymentMethod: {
    type: DataTypes.STRING,
    field: 'payment_method',
    defaultValue: 'UPI',
  },
  paymentStatus: {
    type: DataTypes.STRING,
    field: 'payment_status',
    defaultValue: 'PENDING',
  },
  paymentRef: {
    type: DataTypes.TEXT,
    field: 'payment_ref',
    allowNull: true,
  },
  acceptedAt: {
    type: DataTypes.DATE,
    field: 'accepted_at',
    allowNull: true,
  },
  shoppingAt: {
    type: DataTypes.DATE,
    field: 'shopping_at',
    allowNull: true,
  },
  purchasedAt: {
    type: DataTypes.DATE,
    field: 'purchased_at',
    allowNull: true,
  },
  onTheWayAt: {
    type: DataTypes.DATE,
    field: 'on_the_way_at',
    allowNull: true,
  },
  deliveredAt: {
    type: DataTypes.DATE,
    field: 'delivered_at',
    allowNull: true,
  },
  cancelledAt: {
    type: DataTypes.DATE,
    field: 'cancelled_at',
    allowNull: true,
  },
  expiresAt: {
    type: DataTypes.DATE,
    field: 'expires_at',
    allowNull: true,
  },
  createdAt: {
    type: DataTypes.DATE,
    field: 'created_at',
    defaultValue: DataTypes.NOW,
  },
});

const Store = sequelize.define('stores', {
  id: {
    type: DataTypes.INTEGER,
    autoIncrement: true,
    primaryKey: true,
  },
  name: {
    type: DataTypes.STRING(255),
    allowNull: false,
  },
  category: {
    type: DataTypes.STRING(100),
    allowNull: true,
  },
  lat: {
    type: DataTypes.DOUBLE,
    allowNull: true,
  },
  lng: {
    type: DataTypes.DOUBLE,
    allowNull: true,
  },
  placeId: {
    type: DataTypes.TEXT,
    field: 'place_id',
    allowNull: true,
  },
  address: {
    type: DataTypes.TEXT,
    allowNull: true,
  },
});

const RequestRejection = sequelize.define('request_rejections', {
  requestId: {
    type: DataTypes.UUID,
    field: 'request_id',
    primaryKey: true,
  },
  runnerId: {
    type: DataTypes.UUID,
    field: 'runner_id',
    primaryKey: true,
  },
  createdAt: {
    type: DataTypes.DATE,
    field: 'created_at',
    defaultValue: DataTypes.NOW,
  },
});

const Notification = sequelize.define('notifications', {
  id: {
    type: DataTypes.UUID,
    defaultValue: DataTypes.UUIDV4,
    primaryKey: true,
  },
  userId: {
    type: DataTypes.UUID,
    field: 'user_id',
    allowNull: false,
  },
  title: {
    type: DataTypes.TEXT,
    allowNull: false,
  },
  body: {
    type: DataTypes.TEXT,
    allowNull: false,
  },
  type: {
    type: DataTypes.TEXT,
    allowNull: false,
  },
  referenceId: {
    type: DataTypes.UUID,
    field: 'reference_id',
    allowNull: true,
  },
  isRead: {
    type: DataTypes.BOOLEAN,
    field: 'is_read',
    defaultValue: false,
  },
  createdAt: {
    type: DataTypes.DATE,
    field: 'created_at',
    defaultValue: DataTypes.NOW,
  },
});

// Associations
User.hasMany(Run, { foreignKey: 'runnerId', as: 'runs' });
Run.belongsTo(User, { foreignKey: 'runnerId', as: 'runner' });

Run.hasMany(Request, { foreignKey: 'runId', as: 'requests' });
Request.belongsTo(Run, { foreignKey: 'runId', as: 'run' });

User.hasMany(Request, { foreignKey: 'requesterId', as: 'sentRequests' });
Request.belongsTo(User, { foreignKey: 'requesterId', as: 'requester' });

User.hasMany(Request, { foreignKey: 'runnerId', as: 'assignedRequests' });
Request.belongsTo(User, { foreignKey: 'runnerId', as: 'assignedRunner' });

User.hasMany(Notification, { foreignKey: 'userId', as: 'notifications' });
Notification.belongsTo(User, { foreignKey: 'userId', as: 'user' });

module.exports = {
  sequelize,
  Sequelize,
  Op,
  User,
  Run,
  Request,
  Store,
  RequestRejection,
  Notification,
};
