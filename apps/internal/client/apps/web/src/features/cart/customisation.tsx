import { sizeLabel, type Size } from '@/lib/labels';

import { cartMessages } from './messages';

/** 항목에 새길 이름과 번호, 배지. 둘 다 없으면 아무것도 보이지 않는다. */
export function Customisation({
  marking,
  badge,
}: {
  marking: { name: string; number: number } | null;
  badge: { name: string | null } | null;
}) {
  return (
    (marking || badge) && (
      <dl className="mt-1.5 text-[13px] text-muted">
        {marking && (
          <>
            <Choice label={cartMessages.name} value={marking.name} />
            <Choice label={cartMessages.number} value={String(marking.number)} />
          </>
        )}
        {badge && <Choice label={cartMessages.badge} value={badge.name ?? cartMessages.unknownBadge} />}
      </dl>
    )
  );
}

export function sizeText(size: Size): string {
  return size === 'ONE_SIZE' ? sizeLabel[size] : cartMessages.size(sizeLabel[size]);
}

function Choice({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="inline font-semibold text-ink">{label}:</dt> <dd className="inline wrap-anywhere">{value}</dd>
    </div>
  );
}
