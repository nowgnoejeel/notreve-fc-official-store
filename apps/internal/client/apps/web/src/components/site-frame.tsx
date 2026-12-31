'use client';

import { usePathname } from 'next/navigation';
import type { ReactNode } from 'react';

const FULL_SCREEN_PATHS = ['/login', '/signup'];

/** 로그인과 가입 화면에는 머리글과 바닥글을 두지 않는다. */
export function SiteFrame({ header, footer, children }: { header: ReactNode; footer: ReactNode; children: ReactNode }) {
  if (FULL_SCREEN_PATHS.includes(usePathname())) {
    return (
      <main id="content" className="grid flex-1">
        {children}
      </main>
    );
  }
  return (
    <>
      {header}
      <main id="content" className="mx-auto w-full max-w-[1600px]">
        {children}
      </main>
      {footer}
    </>
  );
}
