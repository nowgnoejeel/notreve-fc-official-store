import { mkdirSync, mkdtempSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';

import { brandImage, shirtBackImage } from './brand-image';

beforeEach(() => {
  const directory = mkdtempSync(join(tmpdir(), 'brand-image-'));
  mkdirSync(join(directory, 'public/local'), { recursive: true });
  writeFileSync(join(directory, 'public/local/back-home.png'), '');
  vi.spyOn(process, 'cwd').mockReturnValue(directory);
});

afterEach(() => {
  vi.restoreAllMocks();
});

test('저장소에 있는 이미지의 경로를 돌려준다', () => {
  expect(brandImage('emblem')).toBe('/brand/emblem.png');
});

test('로컬에 유니폼 뒷면 사진이 있으면 그것을 쓴다', () => {
  expect(shirtBackImage('back-home')).toBe('/local/back-home.png');
});

test('로컬에 유니폼 뒷면 사진이 없으면 대체 그림을 쓴다', () => {
  expect(shirtBackImage('back-away')).toBe('/brand/back-away.svg');
});
