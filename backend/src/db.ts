import { Pool } from 'pg';
import dotenv from 'dotenv';

dotenv.config();

const connectionString = process.env.DATABASE_URL;
if (!connectionString) {
  console.warn('DATABASE_URL manquant — définissez-le dans les variables d’environnement avant de démarrer.');
}

export const pool = new Pool({
  connectionString: connectionString || 'postgresql://postgres@localhost:5432/fasogros_db',
  ssl: process.env.NODE_ENV === 'production' && connectionString && !connectionString.includes('localhost')
    ? { rejectUnauthorized: true }
    : false,
  max: 20,
  idleTimeoutMillis: 30000,
});
