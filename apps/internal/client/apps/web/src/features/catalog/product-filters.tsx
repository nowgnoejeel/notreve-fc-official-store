import Link from 'next/link';

import { categoryLabel, kitTypeLabel, sizeLabel } from '@/lib/labels';

import { catalogMessages } from './messages';
import { productsHref, type ProductSearch } from './product-search';

const GROUPS = [
  { name: 'category', title: catalogMessages.category, labels: categoryLabel },
  { name: 'kitType', title: catalogMessages.kitType, labels: kitTypeLabel },
  { name: 'size', title: catalogMessages.size, labels: sizeLabel },
] as const;

/** 자바스크립트 없이도 고를 수 있도록 링크로 만든다. */
export function ProductFilters({ search }: { search: ProductSearch }) {
  return GROUPS.map(({ name, title, labels }) => (
    <section key={name} className="border-t border-line px-0.5 py-4.5">
      <h2 className="mb-2.5 text-[15px] font-semibold">{title}</h2>
      <ul>
        {[undefined, ...Object.keys(labels)].map((value) => (
          <li key={value ?? 'all'}>
            <FilterLink
              href={productsHref({ ...search, [name]: value, page: 0 })}
              selected={search[name] === value}
              label={value ? (labels as Record<string, string>)[value] : catalogMessages.all}
            />
          </li>
        ))}
      </ul>
    </section>
  ));
}

function FilterLink({ href, selected, label }: { href: string; selected: boolean; label: string }) {
  return (
    <Link
      href={href}
      aria-current={selected ? 'true' : undefined}
      className="group flex min-h-7.5 items-center gap-2.5 text-sm hover:underline hover:underline-offset-4 aria-[current]:font-semibold"
    >
      <span
        aria-hidden="true"
        className="size-5 rounded-full border border-control transition-[border-width] group-aria-[current]:border-6 group-aria-[current]:border-black"
      />
      {label}
    </Link>
  );
}
