import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { Loading } from '@/components/loading';
import { formatDateTime } from '@/lib/format';
import { commonMessages, sizeLabel, stockChangeLabel } from '@/lib/labels';

import { AdminTable } from './list';
import { adminMessages } from './messages';
import { Modal } from './modal';
import { formatChange, useStockChanges, type ListedStock } from './stock';

export function StockHistoryDialog({ stock, onClose }: { stock: ListedStock; onClose: () => void }) {
  const [page, setPage] = useState(0);
  return (
    <Modal wide title={adminMessages.stockHistory} onClose={onClose}>
      <p className="mb-3 text-sm wrap-anywhere">
        {stock.productName}, {sizeLabel[stock.size]}
      </p>
      <Changes variantId={stock.variantId} page={page} onPage={setPage} />
      <div className="mt-5 flex justify-end">
        <button type="button" onClick={onClose} className={buttonStyles.secondary}>
          {adminMessages.close}
        </button>
      </div>
    </Modal>
  );
}

function Changes({
  variantId,
  page,
  onPage,
}: {
  variantId: number;
  page: number;
  onPage: (page: number) => void;
}) {
  const { data: changes, error } = useStockChanges(variantId, page);
  if (!changes) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  if (changes.totalCount === 0) {
    return <p className="py-6 text-center text-sm">{adminMessages.noStockChanges}</p>;
  }
  const pageCount = Math.ceil(changes.totalCount / changes.pageSize);
  return (
    <>
      <AdminTable
        label={adminMessages.stockHistory}
        columns={[
          { label: adminMessages.when },
          { label: adminMessages.type },
          { label: adminMessages.reason },
          { label: adminMessages.change, align: 'right' },
          { label: adminMessages.onHand, align: 'right' },
          { label: adminMessages.reserved, align: 'right' },
        ]}
      >
        {changes.items.map((change) => (
          <tr key={change.id} className="border-b border-line *:py-2 *:pr-3">
            <td className="whitespace-nowrap tabular-nums">{formatDateTime(change.createdAt)}</td>
            <td>{stockChangeLabel[change.type]}</td>
            <td className="min-w-35 wrap-anywhere">{change.reason}</td>
            <td className="text-right tabular-nums">{formatChange(change.quantity)}</td>
            <td className="text-right tabular-nums">{change.onHandAfter}</td>
            <td className="text-right tabular-nums">{change.reservedAfter}</td>
          </tr>
        ))}
      </AdminTable>
      {pageCount > 1 && (
        <nav aria-label={commonMessages.pagination} className="mt-3 flex items-center justify-center gap-1">
          <PageButton label={commonMessages.previousPage} disabled={page === 0} onClick={() => onPage(page - 1)}>
            ‹
          </PageButton>
          <span className="px-2 text-sm">
            {page + 1} / {pageCount}
          </span>
          <PageButton label={commonMessages.nextPage} disabled={page >= pageCount - 1} onClick={() => onPage(page + 1)}>
            ›
          </PageButton>
        </nav>
      )}
    </>
  );
}

function PageButton({
  label,
  disabled,
  onClick,
  children,
}: {
  label: string;
  disabled: boolean;
  onClick: () => void;
  children: string;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={disabled}
      onClick={onClick}
      className="grid h-9 min-w-9 place-items-center hover:underline disabled:invisible"
    >
      {children}
    </button>
  );
}
