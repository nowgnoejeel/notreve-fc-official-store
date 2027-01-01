import type { Metadata } from 'next';

import { BadgeList } from '@/features/admin/badge-list';
import { adminMessages } from '@/features/admin/messages';

export const metadata: Metadata = { title: adminMessages.badges };

export default function AdminBadgesPage() {
  return <BadgeList />;
}
