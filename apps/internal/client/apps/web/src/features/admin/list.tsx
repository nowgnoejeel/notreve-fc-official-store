'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import type { FormEvent, ReactNode } from 'react';

import { buttonStyles } from '@/components/button';
import { Select } from '@/components/select';
import { MAX_QUERY_LENGTH } from '@/features/catalog/product-search';
import { textOf } from '@/lib/form';

import { adminHref } from './admin-search';
import { adminMessages } from './messages';

/**
 * 목록의 상태 선택과 검색. 바꾸면 첫 페이지로 간다.
 *
 * @param options 상태의 값과 이름. 값이 비어 있으면 주소에 넣지 않는다.
 */
export function ListTools({
  path,
  statusLabel,
  options,
  status,
  searchLabel,
  q,
}: {
  path: string;
  statusLabel: string;
  options: { value: string; label: string }[];
  status: string;
  searchLabel: string;
  q: string;
}) {
  const router = useRouter();

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    router.push(adminHref(path, { status: textOf(form, 'status'), q: textOf(form, 'q').trim() }));
  }

  return (
    <form role="search" onSubmit={submit} className="mb-4 flex flex-wrap gap-2.5">
      {/* 뒤로 가면 주소의 조건으로 다시 그린다. */}
      <Select
        key={`status-${status}`}
        name="status"
        aria-label={statusLabel}
        defaultValue={status}
        onChange={(event) => event.currentTarget.form?.requestSubmit()}
      >
        {options.map(({ value, label }) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </Select>
      <input
        key={`q-${q}`}
        type="search"
        name="q"
        defaultValue={q}
        maxLength={MAX_QUERY_LENGTH}
        aria-label={searchLabel}
        placeholder={searchLabel}
        className="h-12.5 w-70 max-w-full rounded-[3px] border border-control px-3 text-sm"
      />
      <button className={buttonStyles.secondary}>{adminMessages.search}</button>
    </form>
  );
}

/** 좁은 화면에서는 화면이 아니라 표만 가로로 움직인다. */
export function AdminTable({
  label,
  columns,
  children,
}: {
  label: string;
  columns: { label: string; align?: 'right' }[];
  children: ReactNode;
}) {
  return (
    <div className="overflow-x-auto">
      <table aria-label={label} className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-ink text-[13px] text-muted">
            {columns.map((column) => (
              <th
                key={column.label}
                scope="col"
                className={`whitespace-nowrap py-2 pr-3 font-semibold ${column.align === 'right' ? 'text-right' : 'text-left'}`}
              >
                {column.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}

/** 맞는 항목은 있는데 이 페이지만 비었으면 첫 페이지로 가는 링크를 보여준다. */
export function EmptyList({
  totalCount,
  message,
  firstPageHref,
}: {
  totalCount: number;
  message: string;
  firstPageHref: string;
}) {
  if (totalCount === 0) {
    return <p className="py-11 text-center">{message}</p>;
  }
  return (
    <div className="py-11 text-center">
      <p className="mb-6">{adminMessages.emptyPage}</p>
      <Link href={firstPageHref} className={buttonStyles.primary}>
        {adminMessages.backToFirstPage}
      </Link>
    </div>
  );
}
