import type { Metadata } from 'next';
import type { ReactNode } from 'react';

import { AdminFrame } from '@/features/admin/admin-frame';
import { adminMessages } from '@/features/admin/messages';
import { RequireAdmin } from '@/features/admin/require-admin';
import { brandImage } from '@/lib/brand-image';

export const metadata: Metadata = {
  title: { default: adminMessages.title, template: `%s | ${adminMessages.title}` },
};

export default function AdminLayout({ children }: { children: ReactNode }) {
  return (
    <RequireAdmin>
      <AdminFrame emblem={brandImage('emblem')}>{children}</AdminFrame>
    </RequireAdmin>
  );
}
