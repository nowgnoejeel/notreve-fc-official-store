import { describe, expect, test } from 'vitest';

import { layOutName, MAX_ANGLE } from './name-arc';

describe('layOutName', () => {
  test('가운데를 기준으로 양쪽에 같은 각도로 펼친다', () => {
    const { letters } = layOutName('OTTO');
    expect(letters.map(({ letter }) => letter)).toEqual(['O', 'T', 'T', 'O']);
    expect(letters[0].angle).toBeCloseTo(-letters[3].angle);
    expect(letters[1].angle).toBeCloseTo(-letters[2].angle);
    expect(letters[0].angle).toBeLessThan(letters[1].angle);
  });

  test('폭이 넓은 글자에 자리를 더 준다', () => {
    const spread = (name: string) => {
      const { letters } = layOutName(name);
      return letters[1].angle - letters[0].angle;
    };
    expect(spread('WW')).toBeGreaterThan(spread('II'));
  });

  test('긴 이름은 글자를 줄여 정해진 각도 안에 넣는다', () => {
    const long = layOutName('WWWWWWWWWWWW');
    expect(long.fontSize).toBeLessThan(layOutName('BARRY').fontSize);
    expect(long.letters.at(-1)!.angle - long.letters[0].angle).toBeLessThan(MAX_ANGLE);
  });

  test('이름이 없으면 글자도 없다', () => {
    expect(layOutName('').letters).toEqual([]);
  });
});
