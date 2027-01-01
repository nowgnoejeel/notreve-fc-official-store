import type { FormEvent } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { formatPrice } from '@/lib/format';

import { adminMessages } from './messages';
import { CheckOption, Section } from './page-parts';
import { useChangeProductBadges, type AdminProduct } from './products';
import { useBadges } from './settings';

/** 고객이 이 상품에 붙일 수 있는 배지 */
export function ProductBadges({
  product,
  onNotice,
}: {
  product: AdminProduct;
  onNotice: (message: string | null) => void;
}) {
  const { data: badges, error } = useBadges();
  const change = useChangeProductBadges(product.id);
  const linked = new Set(product.badges.map(({ id }) => id));

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onNotice(null);
    const badgeIds = new FormData(event.currentTarget).getAll('badgeIds').map(Number);
    change.mutate(badgeIds, { onSuccess: () => onNotice(adminMessages.badgesSaved) });
  }

  return (
    <Section title={adminMessages.badges}>
      {!badges ? (
        error ? (
          <ErrorMessage error={error} />
        ) : (
          <Loading />
        )
      ) : badges.length === 0 ? (
        <p className="text-sm text-muted">{adminMessages.noBadges}</p>
      ) : (
        <form onSubmit={submit} className="grid justify-items-start gap-2.5">
          {badges.map(({ id, name, price }) => (
            <CheckOption
              key={id}
              name="badgeIds"
              value={id}
              label={adminMessages.badgePrice(name, formatPrice(price))}
              defaultChecked={linked.has(id)}
            />
          ))}
          <ErrorMessage error={change.error} />
          <button disabled={change.isPending} className={`${buttonStyles.small} mt-1.5`}>
            {adminMessages.saveBadges}
          </button>
        </form>
      )}
    </Section>
  );
}
