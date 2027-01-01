import 'server-only';

import { existsSync } from 'node:fs';
import { join } from 'node:path';

export type BrandImageName =
  | 'emblem'
  | 'wordmark'
  | 'banner-1'
  | 'banner-2'
  | 'banner-3'
  | 'banner-4'
  | 'badge-reimerp-league-player'
  | 'badge-no-room-for-racism';

export type ShirtBackImageName = 'back-home' | 'back-away' | 'back-third' | 'back-goalkeeper';

export function brandImage(name: BrandImageName): string {
  return `/brand/${name}.png`;
}

/** 저장소에 올리지 않은 사진이 있으면 그것을, 없으면 직접 그린 대체 그림을 쓴다. */
export function shirtBackImage(name: ShirtBackImageName): string {
  const hasLocalImage = existsSync(join(process.cwd(), 'public', 'local', `${name}.png`));
  return hasLocalImage ? `/local/${name}.png` : `/brand/${name}.svg`;
}
