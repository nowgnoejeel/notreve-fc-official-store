'use client';

import Form from 'next/form';

import { Select } from '@/components/select';
import { sortLabel } from '@/lib/labels';

import { catalogMessages } from './messages';
import { PAGE_SIZES, type ProductSearch } from './product-search';

/** 정렬과 표시 개수. 바꾸면 첫 페이지로 간다. */
export function ListOptionsForm({ search }: { search: ProductSearch }) {
  const { group, category, audience, clearance, kitType, size, q, sort, pageSize } = search;
  return (
    <Form action="/products" className="flex items-center gap-2">
      {Object.entries({ group, category, audience, clearance, kitType, size, q }).map(
        ([name, value]) => value && <input key={name} type="hidden" name={name} value={String(value)} />,
      )}
      <Select
        key={`sort-${sort}`}
        name="sort"
        aria-label={catalogMessages.sortBy}
        defaultValue={sort}
        onChange={(event) => event.currentTarget.form?.requestSubmit()}
      >
        {Object.entries(sortLabel).map(([value, label]) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </Select>
      <Select
        key={`pageSize-${pageSize}`}
        name="pageSize"
        aria-label={catalogMessages.itemsPerPage}
        defaultValue={pageSize}
        onChange={(event) => event.currentTarget.form?.requestSubmit()}
      >
        {PAGE_SIZES.map((count) => (
          <option key={count} value={count}>
            {catalogMessages.items(count)}
          </option>
        ))}
      </Select>
      <noscript>
        <button className="h-12 border border-control px-4 text-sm font-semibold">{catalogMessages.apply}</button>
      </noscript>
    </Form>
  );
}
