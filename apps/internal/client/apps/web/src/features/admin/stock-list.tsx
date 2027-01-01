'use client';

import Link from 'next/link';
import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { PageLinks } from '@/components/page-links';
import { Thumbnail } from '@/components/thumbnail';
import { productStatusLabel, sizeLabel } from '@/lib/labels';

import { adminHref } from './admin-search';
import { AdminTable, EmptyList, ListTools } from './list';
import { adminMessages, stockWarningLabel } from './messages';
import { Notice } from './page-parts';
import { stockWarningOf, useStocks, type ListedStock, type StockSearch } from './stock';
import { AdjustStockDialog, ReceiveStockDialog } from './stock-change-dialog';
import { StockHistoryDialog } from './stock-history-dialog';

const PATH = '/admin/stock';

/** 판매 중이 기본이라 주소에 넣지 않는다. */
const STATUS_OPTIONS = [
  { value: '', label: productStatusLabel.ON_SALE },
  { value: 'DRAFT', label: productStatusLabel.DRAFT },
  { value: 'STOPPED', label: productStatusLabel.STOPPED },
  { value: 'ALL', label: adminMessages.allStatuses },
];

const ACTIONS = [
  { type: 'RECEIVE', label: adminMessages.receive },
  { type: 'ADJUST', label: adminMessages.adjust },
  { type: 'HISTORY', label: adminMessages.history },
] as const;

type Opened = { type: (typeof ACTIONS)[number]['type']; stock: ListedStock };

export function StockList({ search }: { search: StockSearch }) {
  const { q, page } = search;
  const status = search.status === 'ON_SALE' ? '' : search.status;
  const { data: stocks, error } = useStocks(search);
  const [opened, setOpened] = useState<Opened | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const hrefOf = (page: number) => adminHref(PATH, { status, q, page: page + 1 });
  const close = () => setOpened(null);

  function open(next: Opened) {
    setNotice(null);
    setOpened(next);
  }

  function done(stock: ListedStock, available: number) {
    setOpened(null);
    setNotice(adminMessages.stockUpdated(stock.productName, sizeLabel[stock.size], available));
  }

  // 거절된 뒤 다시 불러왔으면 창에도 최신 수량을 보여준다.
  const stock = opened && (stocks?.items.find(({ variantId }) => variantId === opened.stock.variantId) ?? opened.stock);

  return (
    <>
      <Notice message={notice} />
      <ListTools
        path={PATH}
        statusLabel={adminMessages.productStatus}
        options={STATUS_OPTIONS}
        status={status}
        searchLabel={adminMessages.productName}
        q={q}
      />
      <p className="mb-2 text-[13px] text-muted">{adminMessages.stockOrder}</p>
      {!stocks ? (
        error ? (
          <ErrorMessage error={error} />
        ) : (
          <Loading />
        )
      ) : stocks.items.length === 0 ? (
        <EmptyList totalCount={stocks.totalCount} message={adminMessages.noStock} firstPageHref={hrefOf(0)} />
      ) : (
        <>
          <StockTable stocks={stocks.items} onOpen={open} />
          <div className="mt-5 flex justify-center empty:hidden">
            <PageLinks page={page} pageCount={Math.ceil(stocks.totalCount / stocks.pageSize)} hrefOf={hrefOf} />
          </div>
        </>
      )}
      {stock && opened.type === 'RECEIVE' && (
        <ReceiveStockDialog stock={stock} onDone={(available) => done(stock, available)} onClose={close} />
      )}
      {stock && opened.type === 'ADJUST' && (
        <AdjustStockDialog stock={stock} onDone={(available) => done(stock, available)} onClose={close} />
      )}
      {stock && opened.type === 'HISTORY' && <StockHistoryDialog stock={stock} onClose={close} />}
    </>
  );
}

function StockTable({ stocks, onOpen }: { stocks: ListedStock[]; onOpen: (opened: Opened) => void }) {
  return (
    <AdminTable
      label={adminMessages.stock}
      columns={[
        { label: adminMessages.product },
        { label: adminMessages.size },
        { label: adminMessages.onHand, align: 'right' },
        { label: adminMessages.reserved, align: 'right' },
        { label: adminMessages.available, align: 'right' },
        { label: adminMessages.actions, align: 'right' },
      ]}
    >
      {stocks.map((stock) => (
        <tr key={stock.variantId} className="border-b border-line *:py-2.5 *:pr-3">
          <td>
            <div className="flex min-w-50 items-center gap-3">
              <span className="grid w-11 shrink-0">
                <Thumbnail url={stock.imageUrl} />
              </span>
              <span>
                <Link
                  href={`/admin/products/${stock.productId}`}
                  className="text-link underline-offset-4 wrap-anywhere hover:underline"
                >
                  {stock.productName}
                </Link>
                {stock.productStatus !== 'ON_SALE' && (
                  <span className="block text-[13px] text-muted">{productStatusLabel[stock.productStatus]}</span>
                )}
              </span>
            </div>
          </td>
          <td className="whitespace-nowrap">{sizeLabel[stock.size]}</td>
          <td className="text-right tabular-nums">{stock.onHand}</td>
          <td className="text-right tabular-nums">{stock.reserved}</td>
          <td data-testid="available" className="whitespace-nowrap text-right tabular-nums">
            <Available quantity={stock.available} />
          </td>
          <td>
            <div className="flex justify-end gap-1.5">
              {ACTIONS.map(({ type, label }) => (
                <button
                  key={type}
                  type="button"
                  aria-label={`${label} ${stock.productName}, ${sizeLabel[stock.size]}`}
                  onClick={() => onOpen({ type, stock })}
                  className={buttonStyles.small}
                >
                  {label}
                </button>
              ))}
            </div>
          </td>
        </tr>
      ))}
    </AdminTable>
  );
}

/** 색만으로 구분하지 않도록 글자로도 알린다. */
function Available({ quantity }: { quantity: number }) {
  const warning = stockWarningOf(quantity);
  return (
    <>
      <b className={`font-semibold ${warning ? 'text-danger' : ''}`}>{quantity}</b>
      {warning && <span className="block text-[13px] text-danger">{stockWarningLabel[warning]}</span>}
    </>
  );
}
