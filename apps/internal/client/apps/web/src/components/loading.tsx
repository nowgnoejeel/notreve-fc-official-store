import { commonMessages } from '@/lib/labels';

export function Loading() {
  return (
    <p role="status" className="py-11 text-center text-muted">
      {commonMessages.loading}
    </p>
  );
}
