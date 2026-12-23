import type { Product, User } from '../types';
import { LOGO_URL } from '../constants';
import { formatFcfa, getDiscountPercent, normalizeBurkinaPhone } from './format';

function loadImage(src: string): Promise<HTMLImageElement | null> {
  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

function drawRoundedRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.lineTo(x + w - r, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + r);
  ctx.lineTo(x + w, y + h - r);
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  ctx.lineTo(x + r, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - r);
  ctx.lineTo(x, y + r);
  ctx.quadraticCurveTo(x, y, x + r, y);
  ctx.closePath();
}

function wrapText(
  ctx: CanvasRenderingContext2D,
  text: string,
  maxWidth: number,
  maxLines: number
): string[] {
  const words = text.split(' ');
  const lines: string[] = [];
  let current = '';

  for (const word of words) {
    const test = current ? `${current} ${word}` : word;
    if (ctx.measureText(test).width > maxWidth && current) {
      lines.push(current);
      current = word;
      if (lines.length === maxLines) break;
    } else {
      current = test;
    }
  }
  if (lines.length < maxLines && current) {
    lines.push(current);
  }
  return lines;
}

export async function generateWhatsappPosterDataUrl(
  product: Product,
  seller: User | undefined,
  rating: number
): Promise<string> {
  const width = 1080;
  const height = 1350;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d');
  if (!ctx) throw new Error('Canvas non disponible.');

  // Emerald gradient background
  const bg = ctx.createLinearGradient(0, 0, width, height);
  bg.addColorStop(0, '#0F766E');
  bg.addColorStop(0.55, '#115E59');
  bg.addColorStop(1, '#134E4A');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, width, height);

  // Subtle amber halo top-right
  const halo = ctx.createRadialGradient(width - 120, 120, 20, width - 120, 120, 340);
  halo.addColorStop(0, 'rgba(217, 119, 6, 0.35)');
  halo.addColorStop(1, 'rgba(217, 119, 6, 0)');
  ctx.fillStyle = halo;
  ctx.fillRect(0, 0, width, height);

  // Header brand
  const logo = await loadImage(LOGO_URL);
  if (logo) {
    ctx.save();
    drawRoundedRect(ctx, 64, 56, 76, 76, 18);
    ctx.clip();
    ctx.drawImage(logo, 64, 56, 76, 76);
    ctx.restore();
  }

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '800 44px "Plus Jakarta Sans", sans-serif';
  ctx.fillText('BABAKO', 162, 98);
  ctx.fillStyle = '#CCFBF1';
  ctx.font = '500 22px "Inter", sans-serif';
  ctx.fillText('Détail • Gros • Burkina Faso', 162, 128);

  // City pill top-right
  ctx.fillStyle = 'rgba(255,255,255,0.18)';
  drawRoundedRect(ctx, width - 290, 68, 226, 52, 26);
  ctx.fill();
  ctx.fillStyle = '#FEF3C7';
  ctx.font = '700 22px "Inter", sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText(product.city, width - 177, 102);
  ctx.textAlign = 'left';

  // White card container
  drawRoundedRect(ctx, 56, 168, width - 112, 1040, 36);
  ctx.fillStyle = '#FFFFFF';
  ctx.fill();

  // Product photo area
  const imgX = 88;
  const imgY = 200;
  const imgW = width - 176;
  const imgH = 560;
  ctx.save();
  drawRoundedRect(ctx, imgX, imgY, imgW, imgH, 26);
  ctx.clip();
  ctx.fillStyle = '#F1F5F9';
  ctx.fillRect(imgX, imgY, imgW, imgH);
  const prodImg = await loadImage(product.imageUrl);
  if (prodImg) {
    const scale = Math.max(imgW / prodImg.width, imgH / prodImg.height);
    const dw = prodImg.width * scale;
    const dh = prodImg.height * scale;
    ctx.drawImage(prodImg, imgX + (imgW - dw) / 2, imgY + (imgH - dh) / 2, dw, dh);
  }
  ctx.restore();

  // Promo badge
  const discount = getDiscountPercent(product);
  if (discount) {
    ctx.fillStyle = '#DC2626';
    drawRoundedRect(ctx, imgX + 24, imgY + 24, 150, 56, 28);
    ctx.fill();
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '800 28px "Plus Jakarta Sans", sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(`-${discount}%`, imgX + 99, imgY + 62);
    ctx.textAlign = 'left';
  }

  // Category label
  ctx.fillStyle = '#0F766E';
  ctx.font = '700 22px "Inter", sans-serif';
  ctx.fillText(product.category.toUpperCase(), 96, 816);

  // Title
  ctx.fillStyle = '#111827';
  ctx.font = '800 40px "Plus Jakarta Sans", sans-serif';
  const lines = wrapText(ctx, product.title, width - 192, 2);
  lines.forEach((line, i) => {
    ctx.fillText(line, 96, 872 + i * 50);
  });

  // Retail price
  const priceY = 995;
  ctx.fillStyle = '#0F766E';
  ctx.font = '800 54px "Plus Jakarta Sans", sans-serif';
  ctx.fillText(formatFcfa(product.unitPrice), 96, priceY);

  if (product.originalPrice && product.originalPrice > product.unitPrice) {
    ctx.fillStyle = '#9CA3AF';
    ctx.font = '600 28px "Inter", sans-serif';
    const oldText = formatFcfa(product.originalPrice);
    ctx.fillText(oldText, 96, priceY + 42);
    const oldWidth = ctx.measureText(oldText).width;
    ctx.strokeStyle = '#9CA3AF';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(96, priceY + 32);
    ctx.lineTo(96 + oldWidth, priceY + 32);
    ctx.stroke();
  }

  // Wholesale block
  if (product.wholesalePrice && product.wholesalePrice > 0) {
    drawRoundedRect(ctx, 96, 1068, width - 192, 104, 22);
    ctx.fillStyle = '#FEF3C7';
    ctx.fill();
    ctx.strokeStyle = '#F59E0B';
    ctx.lineWidth = 3;
    ctx.stroke();

    ctx.fillStyle = '#B45309';
    ctx.font = '800 24px "Inter", sans-serif';
    ctx.fillText(`PRIX GROS (DÈS ${product.moq} UNITÉS)`, 126, 1110);
    ctx.fillStyle = '#92400E';
    ctx.font = '800 38px "Plus Jakarta Sans", sans-serif';
    ctx.fillText(formatFcfa(product.wholesalePrice), 126, 1152);
  }

  // Footer contact bar
  const sellerName = seller?.fullName || 'Vendeur BABAKO';
  const sellerPhone = seller ? normalizeBurkinaPhone(seller.phone) : '+226 07 45 26 74';
  const ratingText = rating > 0 ? `  •  ★ ${rating.toFixed(1)}` : '';

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '700 28px "Plus Jakarta Sans", sans-serif';
  ctx.fillText(`${sellerName}${ratingText}`, 64, 1266);

  ctx.fillStyle = '#CCFBF1';
  ctx.font = '600 24px "Inter", sans-serif';
  ctx.fillText(`WhatsApp / Appel : ${sellerPhone}`, 64, 1306);

  ctx.fillStyle = '#25D366';
  drawRoundedRect(ctx, width - 290, 1246, 234, 62, 31);
  ctx.fill();
  ctx.fillStyle = '#052E16';
  ctx.font = '800 24px "Inter", sans-serif';
  ctx.textAlign = 'center';
  ctx.fillText('Commander →', width - 173, 1286);
  ctx.textAlign = 'left';

  return canvas.toDataURL('image/png');
}
