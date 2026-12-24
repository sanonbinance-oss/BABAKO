import { Request, Response, NextFunction } from 'express';
import jwt from 'jsonwebtoken';
import crypto from 'crypto';

export type UserRole = 'individual' | 'merchant' | 'wholesaler' | 'super_admin';

export interface AuthPayload {
  userId: string;
  role: UserRole;
  phone: string;
  isAdminTable?: boolean;
}

export interface AuthRequest extends Request {
  user?: AuthPayload;
}

const RUNTIME_SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');
if (!process.env.JWT_SECRET) {
  console.warn('JWT_SECRET non configuré : clé éphémère générée en mémoire pour cette session.');
}

export function normalizePhone(raw: string): string {
  return String(raw || '').replace(/[\s\-().]/g, '');
}

export function isFounderPhone(phone: string): boolean {
  const configured = normalizePhone(process.env.SUPER_ADMIN_PHONE || '+22607452674');
  const candidate = normalizePhone(phone);
  if (configured.length < 8 || candidate.length < 8) return false;
  if (candidate === configured) return true;
  // Compare les 8 derniers chiffres pour tolérer "+22607452674" vs "07452674"
  const cDigits = candidate.replace(/\D/g, '');
  const fDigits = configured.replace(/\D/g, '');
  return cDigits.length >= 8 && fDigits.length >= 8 && cDigits.slice(-8) === fDigits.slice(-8);
}

export function signToken(payload: AuthPayload): string {
  return jwt.sign(payload, RUNTIME_SECRET, { expiresIn: '14d' });
}

export function requireAuth(req: AuthRequest, res: Response, next: NextFunction): void {
  const header = req.headers.authorization;
  if (!header || !header.startsWith('Bearer ')) {
    res.status(401).json({ error: 'Authentification requise.' });
    return;
  }
  try {
    req.user = jwt.verify(header.slice(7), RUNTIME_SECRET) as AuthPayload;
    next();
  } catch {
    res.status(401).json({ error: 'Session expirée ou invalide.' });
  }
}

export function optionalAuth(req: AuthRequest, _res: Response, next: NextFunction): void {
  const header = req.headers.authorization;
  if (header && header.startsWith('Bearer ')) {
    try {
      req.user = jwt.verify(header.slice(7), RUNTIME_SECRET) as AuthPayload;
    } catch {
      req.user = undefined;
    }
  }
  next();
}

export function isSuperAdmin(req: AuthRequest, res: Response, next: NextFunction): void {
  if (!req.user) {
    res.status(401).json({ error: 'Authentification requise.' });
    return;
  }
  if (req.user.role !== 'super_admin' || req.user.isAdminTable !== true) {
    res.status(403).json({ error: 'Accès strictement réservé à l’Administrateur connecté via BABAKO Admin.' });
    return;
  }
  next();
}

export function isSafeHttpUrl(url: string): boolean {
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:' || parsed.protocol === 'http:';
  } catch {
    return false;
  }
}

export function isSafeImageUrl(url: string): boolean {
  const trimmed = String(url || '').trim();
  if (!trimmed) return true;
  const lower = trimmed.toLowerCase();
  if (lower.startsWith('content://') || lower.startsWith('file://')) return false;
  if (isSafeHttpUrl(trimmed)) return true;
  if (trimmed.length > 6_500_000) return false;
  return /^data:image\/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=\s]+$/.test(trimmed);
}
