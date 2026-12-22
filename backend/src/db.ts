import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

const connectionString = process.env.DATABASE_URL;
if (!connectionString) {
  console.warn('DATABASE_URL manquant — définissez-le dans les variables d’environnement avant de démarrer.');
}

const isRemoteSsl =
  Boolean(connectionString) &&
  !connectionString!.includes('localhost') &&
  !connectionString!.includes('127.0.0.1') &&
  (process.env.NODE_ENV === 'production' ||
    connectionString!.includes('sslmode=require') ||
    connectionString!.includes('neon.tech'));

export const pool = new Pool({
  connectionString: connectionString || 'postgresql://postgres@localhost:5432/babako_db',
  ssl: isRemoteSsl ? { rejectUnauthorized: true } : false,
  max: 20,
  idleTimeoutMillis: 30000,
});
