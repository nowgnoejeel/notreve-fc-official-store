import type { KitType } from '@/lib/labels';

import { catalogMessages } from './messages';
import { ARC_RADIUS, LETTER_SCALE, layOutName } from './name-arc';

const INK: Record<KitType, string> = { HOME: '#ffffff', AWAY: '#1f1a4d', THIRD: '#f0b341', GOALKEEPER: '#16181b' };

/**
 * @param kitType 뒷면 이미지가 없는 상품이면 null. 이때는 이름과 번호를 그리지 않는다.
 * @param badge 로고 이미지가 없는 배지면 image가 없다.
 */
export function ShirtPreview({
  image,
  kitType,
  marking,
  badge,
}: {
  image: string | undefined;
  kitType: KitType | null;
  marking: { name: string; number: string } | null;
  badge: { name: string; image: string | undefined } | undefined;
}) {
  const text = kitType && marking;
  const name = layOutName(marking?.name ?? '');
  const description = [text && `${text.name} ${text.number}`.trim(), badge?.name].filter(Boolean).join(', ');
  return (
    <div
      role="img"
      aria-label={catalogMessages.shirtBack(description)}
      className="relative mx-auto aspect-square w-full max-w-62.5 wide:max-w-117.5"
    >
      <img src={image} alt="" className="size-full object-contain" />
      {text && (
        <svg
          viewBox="0 0 1018 1018"
          aria-hidden="true"
          fill={INK[kitType]}
          textAnchor="middle"
          fontWeight="800"
          className="absolute inset-0 size-full"
        >
          {/* 번호를 감싸는 원 위에 한 글자씩 놓는다. 한꺼번에 좁히면 기울어진 글자가 찌그러진다. */}
          <g fontSize={name.fontSize}>
            {name.letters.map(({ letter, angle }, index) => (
              <text
                key={index}
                transform={`translate(509 390) rotate(${angle}) translate(0 ${-ARC_RADIUS}) scale(${LETTER_SCALE} 1)`}
              >
                {letter}
              </text>
            ))}
          </g>
          {/* 두 자리 번호가 이름과 겹치지 않게 폭을 좁힌다. */}
          <text transform="translate(509 525) scale(.76 1)" fontSize="340">
            {text.number}
          </text>
        </svg>
      )}
      {badge?.image && (
        <img src={badge.image} alt="" className="absolute bottom-[2%] left-[76%] w-[16.5%]" />
      )}
    </div>
  );
}
