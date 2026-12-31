/** 글꼴 크기가 1일 때 Inter 800의 글자 폭 */
const WIDTHS: Record<string, number> = {
  A: 0.77, B: 0.665, C: 0.744, D: 0.723, E: 0.61, F: 0.585, G: 0.752, H: 0.749, I: 0.286, J: 0.59, K: 0.738, L: 0.565,
  M: 0.943, N: 0.766, O: 0.773, P: 0.652, Q: 0.782, R: 0.662, S: 0.66, T: 0.677, U: 0.727, V: 0.77, W: 1.059, X: 0.761,
  Y: 0.752, Z: 0.679, ' ': 0.219, "'": 0.354, '-': 0.471,
};
/** 담을 수 없는 글자도 고치기 전까지 미리보기에 나온다. */
const UNKNOWN_WIDTH = 1;

const MAX_FONT_SIZE = 76;
/** 글꼴 크기에 대한 글자 사이의 간격 */
const LETTER_GAP = 0.05;

/** 이름을 쓰는 원의 반지름 */
export const ARC_RADIUS = 205;
/** 이름이 펼쳐지는 최대 각도 */
export const MAX_ANGLE = 130;
/** 유니폼 글꼴처럼 좁아 보이도록 줄이는 글자 폭의 비율 */
export const LETTER_SCALE = 0.78;

/** 이름을 원의 위쪽에 가운데로 맞춰 놓는다. 각도는 맨 위가 0이고 시계 방향으로 커진다. */
export function layOutName(name: string): { fontSize: number; letters: { letter: string; angle: number }[] } {
  const letters = [...name];
  const advances = letters.map((letter) => (WIDTHS[letter] ?? UNKNOWN_WIDTH) * LETTER_SCALE + LETTER_GAP);
  const total = advances.reduce((sum, advance) => sum + advance, 0);
  const maxLength = (MAX_ANGLE * Math.PI * ARC_RADIUS) / 180;
  const fontSize = Math.min(MAX_FONT_SIZE, maxLength / Math.max(total, 1));

  let start = -total / 2;
  return {
    fontSize,
    letters: letters.map((letter, index) => {
      const center = start + advances[index] / 2;
      start += advances[index];
      return { letter, angle: ((center * fontSize) / ARC_RADIUS) * (180 / Math.PI) };
    }),
  };
}
