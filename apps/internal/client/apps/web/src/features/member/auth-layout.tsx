import Link from 'next/link';
import type { ReactNode } from 'react';

import { brandImage } from '@/lib/brand-image';

import { memberMessages } from './messages';

/** 로그인과 가입 화면의 틀. 입력 칸의 테두리를 다른 화면보다 옅게 쓴다. 오른쪽 엠블럼은 넓은 화면에서만 보인다. */
export function AuthLayout({
  title,
  other,
  children,
}: {
  title: string;
  other: { question: string; label: string; href: string };
  children: ReactNode;
}) {
  return (
    <div className="grid tracking-[-0.05em] [--color-control:#f3f3f3] wide:grid-cols-2">
      <div className="bg-[#f7f7f7] px-4 pb-15 wide:px-[14%]">
        <Link href="/" className="inline-block py-4 text-sm text-brand underline-offset-4 hover:underline">
          <span aria-hidden="true">‹ </span>
          {memberMessages.backToStore}
        </Link>
        <div className="pb-6.5 pt-4 text-center wide:pt-14">
          <img src={brandImage('emblem')} alt="" className="mx-auto mb-5.5 w-24 wide:w-29" />
          <h1 className="text-3xl font-bold text-brand">{title}</h1>
        </div>
        <p className="bg-brand p-3 text-center text-white">
          {other.question}{' '}
          <Link href={other.href} className="font-semibold underline underline-offset-4 hover:no-underline">
            {other.label}
          </Link>
        </p>
        <div className="bg-white p-6">{children}</div>
      </div>
      <div aria-hidden="true" className="hidden justify-center bg-brand-dark wide:flex">
        <div className="relative grid w-2/3 place-items-center bg-brand">
          <svg className="absolute inset-0 size-full">
            <defs>
              <pattern id="auth-pattern" width="96" height="48" patternUnits="userSpaceOnUse">
                <path d="M0 36 48 12 96 36" fill="none" stroke="#fff" strokeOpacity=".14" strokeWidth="2.5" />
              </pattern>
            </defs>
            <rect width="100%" height="100%" fill="url(#auth-pattern)" />
          </svg>
          <img src={brandImage('emblem')} alt="" className="relative w-[69%] max-w-90" />
        </div>
      </div>
    </div>
  );
}
