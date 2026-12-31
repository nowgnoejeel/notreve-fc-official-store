import 'server-only';

import { existsSync } from 'node:fs';
import { join } from 'node:path';

export type BrandImageName =
  | 'emblem'
  | 'wordmark'
  | 'banner-1'
  | 'banner-3'
  | 'banner-4'
  | 'banner-5'
  | 'back-home'
  | 'back-away'
  | 'back-third'
  | 'back-goalkeeper'
  | 'badge-reimerp-league-player'
  | 'badge-no-room-for-racism';

/** 저장소에 올리지 않은 이미지가 있으면 그것을, 없으면 직접 그린 대체 이미지를 쓴다. */
export function brandImage(name: BrandImageName): string {
  const hasLocalImage = existsSync(join(process.cwd(), 'public', 'local', `${name}.png`));
  return hasLocalImage ? `/local/${name}.png` : `/brand/${name}.svg`;
}
