'use client';

import { buttonStyles } from '@/components/button';
import { commonMessages } from '@/lib/labels';

export default function ErrorPage({ retry }: { retry: () => void }) {
  return (
    <div role="alert" className="px-4 pt-11 wide:px-10">
      <h1 className="mb-6 text-2xl font-semibold">{commonMessages.unexpectedError}</h1>
      <button type="button" onClick={retry} className={buttonStyles.primary}>
        {commonMessages.tryAgain}
      </button>
    </div>
  );
}
