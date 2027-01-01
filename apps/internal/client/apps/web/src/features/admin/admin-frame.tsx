'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import type { ReactNode } from 'react';

import { memberMessages } from '@/features/member/messages';
import { useLogout, useMember } from '@/features/member/session';

import { adminMessages } from './messages';
import { useOrderCount } from './orders';
import { useOpenReviewCount } from './payment-reviews';

const BAR_LINK = 'py-2 underline-offset-5 hover:underline';

/** @param emblem 엠블럼의 주소. 서버에서만 찾을 수 있어 밖에서 받는다. */
export function AdminFrame({ emblem, children }: { emblem: string; children: ReactNode }) {
  return (
    <>
      <AdminHeader emblem={emblem} />
      <div className="flex-1 wide:grid wide:grid-cols-[212px_minmax(0,1fr)]">
        <AdminMenu />
        <main id="content" className="min-w-0 max-w-[1280px] px-4 pb-14 pt-5.5 wide:px-8 wide:pb-18 wide:pt-7">
          {children}
        </main>
      </div>
    </>
  );
}

function AdminHeader({ emblem }: { emblem: string }) {
  const { member } = useMember();
  const logout = useLogout();
  return (
    <header className="flex h-15 items-center gap-3.5 bg-brand px-4 text-sm font-semibold text-white wide:gap-5 wide:px-6">
      <Link href="/admin" className="mr-auto flex items-center gap-3 underline-offset-5 hover:underline">
        <img src={emblem} alt="" className="h-9.5" />
        {adminMessages.title}
      </Link>
      {logout.error && <p role="alert">{logout.error.message}</p>}
      <Link href="/" className={BAR_LINK}>
        {adminMessages.viewStore}
      </Link>
      <span className="max-w-50 truncate max-wide:hidden">{member?.name}</span>
      <button type="button" disabled={logout.isPending} onClick={() => logout.mutate()} className={BAR_LINK}>
        {memberMessages.signOut}
      </button>
    </header>
  );
}

/** 좁은 화면에서는 위쪽에 가로로 놓는다. */
function AdminMenu() {
  const { data: ordersToPrepare } = useOrderCount('PAID');
  const { data: openReviews } = useOpenReviewCount();
  return (
    <nav
      aria-label={adminMessages.menu}
      className="flex overflow-x-auto border-line bg-surface px-2 text-sm max-wide:border-b wide:block wide:border-r wide:px-0 wide:py-4"
    >
      <MenuLink href="/admin" label={adminMessages.dashboard} />
      <MenuLink href="/admin/orders" label={adminMessages.orders} count={ordersToPrepare} />
      <MenuLink href="/admin/products" label={adminMessages.products} />
      <MenuLink href="/admin/stock" label={adminMessages.stock} />
      <MenuLink href="/admin/payment-reviews" label={adminMessages.paymentReviews} count={openReviews} />
      <p className="pb-1.5 pl-7 pr-6 pt-4.5 text-[13px] text-muted max-wide:hidden">{adminMessages.settings}</p>
      <MenuLink href="/admin/categories" label={adminMessages.categories} />
      <MenuLink href="/admin/badges" label={adminMessages.badges} />
      <MenuLink href="/admin/players" label={adminMessages.players} />
    </nav>
  );
}

/** @param count 처리할 일의 수. 없으면 보여주지 않는다. */
function MenuLink({ href, label, count = 0 }: { href: string; label: string; count?: number }) {
  const pathname = usePathname();
  // 첫 화면의 주소는 다른 모든 화면의 앞부분과 같다.
  const current = pathname === href || (href !== '/admin' && pathname.startsWith(`${href}/`));
  return (
    <Link
      href={href}
      aria-current={current ? 'page' : undefined}
      className={`flex shrink-0 justify-between gap-1.5 whitespace-nowrap px-2.5 py-3 underline-offset-4 hover:underline focus-visible:-outline-offset-3 max-wide:border-b-3 wide:border-l-4 wide:px-6 wide:py-2.5 ${
        current ? 'border-brand bg-white font-semibold' : 'border-transparent'
      }`}
    >
      {label}
      {count > 0 && <b className="font-semibold">{count}</b>}
    </Link>
  );
}
