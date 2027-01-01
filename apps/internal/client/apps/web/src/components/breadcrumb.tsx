import Link from 'next/link';

import { catalogMessages } from '@/features/catalog/messages';
import { commonMessages } from '@/lib/labels';

export function Breadcrumb({ links = [], current }: { links?: { href: string; label: string }[]; current: string }) {
  return (
    <nav aria-label={catalogMessages.breadcrumb} className="px-4 py-3.5 text-[13px] wide:px-6">
      <ol className="flex flex-wrap gap-x-1.5">
        {[{ href: '/', label: commonMessages.home }, ...links].map(({ href, label }) => (
          <li key={href} className="after:ml-1.5 after:content-['/']">
            <Link href={href} className="border-b border-[#aaa] hover:border-ink">
              {label}
            </Link>
          </li>
        ))}
        <li aria-current="page">{current}</li>
      </ol>
    </nav>
  );
}
