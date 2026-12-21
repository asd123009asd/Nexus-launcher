export interface ExtractedPalette {
  primary: string;
  secondary: string;
}

function rgbToHex(r: number, g: number, b: number): string {
  const clamp = (n: number) => Math.max(0, Math.min(255, Math.round(n)));
  return (
    '#' +
    [clamp(r), clamp(g), clamp(b)]
      .map((v) => v.toString(16).padStart(2, '0'))
      .join('')
      .toUpperCase()
  );
}

function liftToReadableAccent(r: number, g: number, b: number): string {
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  const boost = lum < 0.52 ? (0.64 - lum) * 210 : 0;
  return rgbToHex(r + boost * 0.88, g + boost * 0.92, b + boost);
}

export async function extractPaletteFromImage(src: string): Promise<ExtractedPalette | null> {
  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => {
      try {
        const canvas = document.createElement('canvas');
        const size = 48;
        canvas.width = size;
        canvas.height = size;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          resolve(null);
          return;
        }
        ctx.drawImage(img, 0, 0, size, size);
        const { data } = ctx.getImageData(0, 0, size, size);

        let sumR = 0;
        let sumG = 0;
        let sumB = 0;
        let weightSum = 0;

        let secR = 0;
        let secG = 0;
        let secB = 0;
        let secWeight = 0;

        for (let i = 0; i < data.length; i += 4) {
          const r = data[i];
          const g = data[i + 1];
          const b = data[i + 2];
          const max = Math.max(r, g, b);
          const min = Math.min(r, g, b);
          const sat = max === 0 ? 0 : (max - min) / max;
          const lum = (r + g + b) / 3;

          if (lum < 22 || lum > 240) continue;
          const w = 0.35 + sat * 2.5;
          sumR += r * w;
          sumG += g * w;
          sumB += b * w;
          weightSum += w;

          if (i % 16 === 0) {
            secR += r;
            secG += g;
            secB += b;
            secWeight += 1;
          }
        }

        if (weightSum === 0) {
          resolve({ primary: '#82B8E0', secondary: '#8E9BFF' });
          return;
        }

        const primary = liftToReadableAccent(sumR / weightSum, sumG / weightSum, sumB / weightSum);
        const secondary =
          secWeight > 0
            ? liftToReadableAccent((secR / secWeight) * 0.92 + 12, (secG / secWeight) * 0.95 + 10, secB / secWeight + 24)
            : '#8E9BFF';

        resolve({ primary, secondary });
      } catch {
        resolve(null);
      }
    };
    img.onerror = () => resolve(null);
    img.src = src;
  });
}
