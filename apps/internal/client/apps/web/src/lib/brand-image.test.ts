import { mkdirSync, mkdtempSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { afterEach, beforeEach, expect, test, vi } from 'vitest';

import { brandImage } from './brand-image';

beforeEach(() => {
  const directory = mkdtempSync(join(tmpdir(), 'brand-image-'));
  mkdirSync(join(directory, 'public/local'), { recursive: true });
  writeFileSync(join(directory, 'public/local/emblem.png'), '');
  vi.spyOn(process, 'cwd').mockReturnValue(directory);
});

afterEach(() => {
  vi.restoreAllMocks();
});

test('로컬 이미지가 있으면 그것을 쓴다', () => {
  expect(brandImage('emblem')).toBe('/local/emblem.png');
});

test('로컬 이미지가 없으면 대체 이미지를 쓴다', () => {
  expect(brandImage('banner-1')).toBe('/brand/banner-1.svg');
});
