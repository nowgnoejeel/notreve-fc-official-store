'use client';

import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useState } from 'react';

import { buttonStyles } from '@/components/button';
import { ErrorMessage } from '@/components/error-message';
import { TextareaField } from '@/components/field';
import { Loading } from '@/components/loading';
import { PageLinks } from '@/components/page-links';
import { Select } from '@/components/select';
import { fieldErrorsOf, textOf } from '@/lib/form';
import { formatDateTime, formatPrice } from '@/lib/format';

import { adminHref } from './admin-search';
import { FormDialog } from './form-dialog';
import { EmptyList } from './list';
import { adminMessages, paymentReviewText, refundStatusLabel } from './messages';
import { Notice } from './page-parts';
import {
  usePaymentReviews,
  useResolveReview,
  useRetryRefund,
  type PaymentReview,
  type PaymentReviewSearch,
} from './payment-reviews';

const PATH = '/admin/payment-reviews';

/** 열린 항목이 기본이라 주소에 넣지 않는다. */
function hrefOf({ resolved, page }: PaymentReviewSearch): string {
  return adminHref(PATH, { resolved: resolved ? 'true' : undefined, page: page + 1 });
}

export function PaymentReviewList({ search }: { search: PaymentReviewSearch }) {
  const { resolved, page } = search;
  const router = useRouter();
  const { data: reviews, error } = usePaymentReviews(search);
  const retry = useRetryRefund();
  const [closing, setClosing] = useState<PaymentReview | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  function retryRefund(review: PaymentReview) {
    setNotice(null);
    retry.mutate(review.id, { onSuccess: () => setNotice(adminMessages.refundRetried) });
  }

  function openClosing(review: PaymentReview) {
    retry.reset();
    setNotice(null);
    setClosing(review);
  }

  return (
    <>
      <Notice message={notice} error={retry.error} />
      {/* 뒤로 가면 주소의 조건으로 다시 그린다. */}
      <Select
        key={String(resolved)}
        aria-label={adminMessages.show}
        defaultValue={String(resolved)}
        onChange={(event) => router.push(hrefOf({ resolved: event.currentTarget.value === 'true', page: 0 }))}
        className="mb-4"
      >
        <option value="false">{adminMessages.openReviews}</option>
        <option value="true">{adminMessages.closedReviews}</option>
      </Select>
      {!reviews ? (
        error ? (
          <ErrorMessage error={error} />
        ) : (
          <Loading />
        )
      ) : reviews.items.length === 0 ? (
        <EmptyList
          totalCount={reviews.totalCount}
          message={resolved ? adminMessages.noClosedReviews : adminMessages.noOpenReviews}
          firstPageHref={hrefOf({ resolved, page: 0 })}
        />
      ) : (
        <>
          <ul className="max-w-[820px]">
            {reviews.items.map((review) => (
              <ReviewItem
                key={review.id}
                review={review}
                retrying={retry.isPending}
                onRetryRefund={() => retryRefund(review)}
                onClose={() => openClosing(review)}
              />
            ))}
          </ul>
          <div className="mt-5 flex justify-center empty:hidden">
            <PageLinks
              page={page}
              pageCount={Math.ceil(reviews.totalCount / reviews.pageSize)}
              hrefOf={(page) => hrefOf({ resolved, page })}
            />
          </div>
        </>
      )}
      {closing && (
        <CloseReviewDialog
          review={closing}
          onDone={() => {
            setClosing(null);
            setNotice(adminMessages.reviewClosed);
          }}
          onClose={() => setClosing(null)}
        />
      )}
    </>
  );
}

function ReviewItem({
  review,
  retrying,
  onRetryRefund,
  onClose,
}: {
  review: PaymentReview;
  retrying: boolean;
  onRetryRefund: () => void;
  onClose: () => void;
}) {
  const { type, amount, approvedAmount, refundStatus, createdAt, resolvedAt, note } = review;
  const { label, description } = paymentReviewText[type];
  return (
    <li className="border-t border-line py-5.5 text-sm">
      <div className="mb-2.5 flex flex-wrap items-center justify-between gap-x-4 gap-y-1">
        <h2 className="text-base font-semibold">{label}</h2>
        {/* 확인 항목은 주문번호를 몰라 그 주문만 걸러진 목록으로 간다. */}
        <Link
          href={adminHref('/admin/orders', { orderId: review.orderId })}
          className="text-link underline-offset-4 hover:underline"
        >
          {adminMessages.viewOrder}
        </Link>
      </div>
      <p>{description}</p>
      <p className="text-muted">
        {adminMessages.requested(formatPrice(amount))} ·{' '}
        {approvedAmount === null ? adminMessages.notApproved : adminMessages.approved(formatPrice(approvedAmount))}
        {refundStatus && ` · ${refundStatusLabel(refundStatus)}`}
      </p>
      <p className="text-muted">
        {adminMessages.openedAt(formatDateTime(createdAt))}
        {resolvedAt && ` · ${adminMessages.closedAt(formatDateTime(resolvedAt))}`}
      </p>
      {note && (
        <p className="mt-2.5 whitespace-pre-line wrap-anywhere">
          <b className="font-semibold">{adminMessages.note}:</b> {note}
        </p>
      )}
      <div className="mt-3.5 flex flex-wrap gap-2.5 empty:hidden">
        {/* 환불되지 않은 채 닫았어도 다시 시도할 수 있게 한다. */}
        {refundStatus === 'FAILED' && (
          <button type="button" disabled={retrying} onClick={onRetryRefund} className={buttonStyles.smallPrimary}>
            {adminMessages.retryRefund}
          </button>
        )}
        {!resolvedAt && (
          <button type="button" onClick={onClose} className={buttonStyles.small}>
            {adminMessages.closeReview}
          </button>
        )}
      </div>
    </li>
  );
}

function CloseReviewDialog({
  review,
  onDone,
  onClose,
}: {
  review: PaymentReview;
  onDone: () => void;
  onClose: () => void;
}) {
  const resolve = useResolveReview(review.id);
  return (
    <FormDialog
      title={adminMessages.closeReview}
      submitLabel={adminMessages.closeReview}
      closeLabel={adminMessages.back}
      onSubmit={(form) => resolve.mutate({ note: textOf(form, 'note') }, { onSuccess: onDone })}
      onClose={onClose}
      pending={resolve.isPending}
      error={resolve.error}
    >
      <TextareaField label={adminMessages.note} name="note" rows={3} error={fieldErrorsOf(resolve.error).note} />
    </FormDialog>
  );
}
