import Link from 'next/link';
import type { ReactNode } from 'react';

import { audienceLabel, categoryGroupLabel, kitTypeLabel, sizeLabel, type CategoryGroup } from '@/lib/labels';

import { catalogMessages } from './messages';
import { productsHref, type ProductSearch } from './product-search';
import type { Category, Filters } from './products';

/** 받은 값만 보여주고, 값이 없는 항목은 숨긴다. 자바스크립트 없이도 고를 수 있도록 링크로 만든다. */
export function ProductFilters({ search, filters }: { search: ProductSearch; filters: Filters }) {
  return (
    <>
      <CategoryFilter search={search} categories={filters.categories} />
      <OptionFilter
        search={search}
        name="audience"
        title={catalogMessages.gender}
        values={filters.audiences}
        labels={audienceLabel}
      />
      {filters.clearance && (
        <FilterSection title={catalogMessages.clearance}>
          <ul>
            <FilterItem search={search} change={{ clearance: undefined }} label={catalogMessages.all} />
            <FilterItem search={search} change={{ clearance: true }} label={catalogMessages.clearanceOnly} />
          </ul>
        </FilterSection>
      )}
      <OptionFilter
        search={search}
        name="kitType"
        title={catalogMessages.kitType}
        values={filters.kitTypes}
        labels={kitTypeLabel}
      />
      <OptionFilter
        search={search}
        name="size"
        title={catalogMessages.size}
        values={filters.sizes}
        labels={sizeLabel}
      />
    </>
  );
}

export function hasFilters({ categories, audiences, clearance, kitTypes, sizes }: Filters): boolean {
  return clearance || [categories, audiences, kitTypes, sizes].some((values) => values.length > 0);
}

/** 접힌 필터에서도 알 수 있도록 고른 값을 적는다. 카테고리는 목록의 제목에 나오므로 뺀다. */
export function filtersLabel({ audience, clearance, kitType, size }: ProductSearch): string {
  const selected = [
    audience && audienceLabel[audience],
    clearance && catalogMessages.clearance,
    kitType && kitTypeLabel[kitType],
    size && sizeLabel[size],
  ].filter(Boolean);
  return selected.length > 0 ? `${catalogMessages.filters}: ${selected.join(', ')}` : catalogMessages.filters;
}

/** 묶음과 그 아래의 카테고리를 통틀어 하나만 고른다. 이미 고른 묶음은 상품이 없어도 보여준다. */
function CategoryFilter({ search, categories }: { search: ProductSearch; categories: Category[] }) {
  const groups = (Object.keys(categoryGroupLabel) as CategoryGroup[])
    .map((group) => ({ group, inGroup: categories.filter((category) => category.group === group) }))
    .filter(({ group, inGroup }) => inGroup.length > 0 || group === search.group);
  if (groups.length === 0) {
    return null;
  }
  return (
    <FilterSection title={catalogMessages.category}>
      <ul>
        <FilterItem search={search} change={{ group: undefined, category: undefined }} label={catalogMessages.all} />
        {groups.map(({ group, inGroup }) => (
          <FilterItem
            key={group}
            search={search}
            change={{ group, category: undefined }}
            label={categoryGroupLabel[group]}
          >
            <ul className="pl-7.5">
              {inGroup.map(({ id, name }) => (
                <FilterItem
                  key={id}
                  search={search}
                  change={{ group: undefined, category: id }}
                  label={name}
                  group={categoryGroupLabel[group]}
                />
              ))}
            </ul>
          </FilterItem>
        ))}
      </ul>
    </FilterSection>
  );
}

function OptionFilter<T extends string>({
  search,
  name,
  title,
  values,
  labels,
}: {
  search: ProductSearch;
  name: 'audience' | 'kitType' | 'size';
  title: string;
  values: T[];
  labels: Record<T, string>;
}) {
  if (values.length === 0) {
    return null;
  }
  return (
    <FilterSection title={title}>
      <ul>
        <FilterItem search={search} change={{ [name]: undefined }} label={catalogMessages.all} />
        {values.map((value) => (
          <FilterItem key={value} search={search} change={{ [name]: value }} label={labels[value]} />
        ))}
      </ul>
    </FilterSection>
  );
}

function FilterSection({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="border-t border-line px-0.5 py-4.5">
      <h2 className="mb-2.5 text-[15px] font-semibold">{title}</h2>
      {children}
    </section>
  );
}

/**
 * @param change 고르면 바뀌는 조건
 * @param group 이름이 같은 카테고리를 스크린 리더에서도 구분하도록 링크 이름에 넣는 묶음
 */
function FilterItem({
  search,
  change,
  label,
  group,
  children,
}: {
  search: ProductSearch;
  change: Partial<ProductSearch>;
  label: string;
  group?: string;
  children?: ReactNode;
}) {
  const selected = Object.entries(change).every(([name, value]) => search[name as keyof ProductSearch] === value);
  return (
    <li>
      <FilterLink href={productsHref({ ...search, ...change, page: 0 })} selected={selected} label={label} group={group} />
      {children}
    </li>
  );
}

function FilterLink({
  href,
  selected,
  label,
  group,
}: {
  href: string;
  selected: boolean;
  label: string;
  group?: string;
}) {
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
      <span>
        {group && <span className="sr-only">{group} </span>}
        {label}
      </span>
    </Link>
  );
}
