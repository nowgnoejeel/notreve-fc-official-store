import type { Metadata } from 'next';

import { Dashboard } from '@/features/admin/dashboard';
import { adminMessages } from '@/features/admin/messages';

export const metadata: Metadata = { title: adminMessages.dashboard };

export default function AdminPage() {
  return <Dashboard />;
}
