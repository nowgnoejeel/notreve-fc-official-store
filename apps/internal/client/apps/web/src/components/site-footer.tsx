import Link from 'next/link';
import type { ReactNode } from 'react';

import { MENUS } from '@/features/catalog/menus';
import { productsHref } from '@/features/catalog/product-search';
import { commonMessages } from '@/lib/labels';

export function SiteFooter() {
  const link = 'underline-offset-4 hover:underline';
  return (
    <footer className="mx-auto mt-auto w-full max-w-[1600px] pt-16 wide:pt-24">
      <div className="grid gap-6 bg-surface px-4 py-6.5 text-[13px] wide:grid-cols-3 wide:px-10 wide:py-9.5">
        <Section title={commonMessages.shop}>
          <ul className="grid gap-2">
            <li>
              <Link className={link} href={productsHref()}>
                {commonMessages.allProducts}
              </Link>
            </li>
            <li>
              <Link className={link} href={productsHref(MENUS.kits.search)}>
                {MENUS.kits.label}
              </Link>
            </li>
            <li>
              <Link className={link} href={productsHref(MENUS.clearance.search)}>
                {MENUS.clearance.label}
              </Link>
            </li>
          </ul>
        </Section>
        <Section title={commonMessages.deliveryAndCancellation}>
          <ul className="grid gap-2">
            <li>{commonMessages.shippingFees}</li>
            <li>{commonMessages.cancellation}</li>
          </ul>
        </Section>
        <Section title={commonMessages.about}>
          <p>{commonMessages.portfolio}</p>
        </Section>
      </div>
    </footer>
  );
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section>
      <h2 className="mb-2.5 text-sm font-semibold">{title}</h2>
      {children}
    </section>
  );
}
