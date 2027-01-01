import type { Metadata } from 'next';

import { PlayerList } from '@/features/admin/player-list';
import { adminMessages } from '@/features/admin/messages';

export const metadata: Metadata = { title: adminMessages.players };

export default function AdminPlayersPage() {
  return <PlayerList />;
}
