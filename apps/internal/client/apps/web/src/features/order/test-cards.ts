/** 가짜 결제 서버의 상황을 고르는 토큰. 실제 카드 정보는 받지 않는다. */
export const testCards: { token: string; label: string; description?: string }[] = [
  { token: 'tok_approve', label: 'Approved' },
  { token: 'tok_decline', label: 'Declined' },
  {
    token: 'tok_response_lost',
    label: 'Approved, response lost',
    description: 'It takes a while to confirm the result.',
  },
  { token: 'tok_duplicate_notification', label: 'Duplicate notification' },
  { token: 'tok_refund_fail', label: 'Refund fails' },
  { token: 'tok_amount_mismatch', label: 'Amount mismatch' },
  {
    token: 'tok_late_approval',
    label: 'Late approval',
    description: 'Approved about 35 minutes later, after the order expires.',
  },
];
